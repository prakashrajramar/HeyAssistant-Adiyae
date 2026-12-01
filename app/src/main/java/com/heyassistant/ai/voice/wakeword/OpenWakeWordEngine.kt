package com.heyassistant.ai.voice.wakeword

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import com.heyassistant.ai.domain.model.WakeWordStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.FloatBuffer

class OpenWakeWordEngine(
    private val context: Context
) : WakeWordEngine {

    companion object {
        private const val TAG = "OpenWakeWord"

        private const val SAMPLE_RATE = 16000
        private const val CHUNK_SIZE = 1280
        private const val AUDIO_CONTEXT = 480

        private const val MEL_FRAMES = 76
        private const val MEL_BINS = 32

        private const val EMBEDDING_SIZE = 96
        private const val FEATURE_FRAMES = 16

        private const val MEL_MODEL =
            "models/melspectrogram.onnx"

        private const val EMBEDDING_MODEL =
            "models/embedding_model.onnx"

        private const val WAKE_MODEL =
            "models/adiyae.onnx"
    }

    private val _status =
        MutableStateFlow<WakeWordStatus>(
            WakeWordStatus.Disabled
        )

    override val status: StateFlow<WakeWordStatus> =
        _status.asStateFlow()

    private val environment =
        OrtEnvironment.getEnvironment()

    private val mainHandler =
        Handler(Looper.getMainLooper())

    @Volatile
    private var running = false

    @Volatile
    private var generation = 0L

    private var recorder: AudioRecord? = null
    private var worker: Thread? = null

    override fun hasCustomKeywordAsset(): Boolean {
        return listOf(
            MEL_MODEL,
            EMBEDDING_MODEL,
            WAKE_MODEL
        ).all { path ->
            runCatching {
                context.assets.open(path).use { true }
            }.getOrDefault(false)
        }
    }

    private fun loadModel(
        path: String
    ): OrtSession {

        val bytes = context.assets.open(path).use {
            it.readBytes()
        }

        return OrtSession.SessionOptions().use { options ->
            options.setIntraOpNumThreads(1)
            options.setInterOpNumThreads(1)
            options.addConfigEntry("session.intra_op.allow_spinning", "0")
            options.addConfigEntry("session.inter_op.allow_spinning", "0")

            environment.createSession(bytes, options)
        }
    }

    private fun predict(
        session: OrtSession,
        inputName: String,
        data: FloatArray,
        shape: LongArray
    ): FloatArray {

        return OnnxTensor.createTensor(
            environment,
            FloatBuffer.wrap(data),
            shape
        ).use { tensor ->

            session.run(
                mapOf(inputName to tensor)
            ).use { result ->

                val output = result[0] as OnnxTensor
                val buffer = output.floatBuffer

                FloatArray(buffer.remaining()).also {
                    buffer.get(it)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    @Synchronized
    override fun start(
        accessKey: String,
        sensitivity: Float,
        onWakeWordDetected: () -> Unit
    ): WakeWordStatus {

        stop()

        if (worker?.isAlive == true) {
            return updateStatus(
                WakeWordStatus.Error(
                    "Previous audio worker is still stopping"
                )
            )
        }

        if (
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return updateStatus(
                WakeWordStatus.PermissionDenied
            )
        }

        if (!hasCustomKeywordAsset()) {
            return updateStatus(
                WakeWordStatus.MissingModelFile
            )
        }

        var melSession: OrtSession? = null
        var embeddingSession: OrtSession? = null
        var wakeSession: OrtSession? = null
        var audio: AudioRecord? = null

        try {

            val mel = loadModel(MEL_MODEL)
            melSession = mel

            val embedding = loadModel(EMBEDDING_MODEL)
            embeddingSession = embedding

            val wake = loadModel(WAKE_MODEL)
            wakeSession = wake

            val minBufferSize =
                AudioRecord.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )

            require(minBufferSize > 0) {
                "Unsupported microphone configuration"
            }

            val audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minBufferSize, CHUNK_SIZE * 4)
            )

            audio = audioRecord

            check(
                audioRecord.state ==
                    AudioRecord.STATE_INITIALIZED
            ) {
                "Microphone initialization failed"
            }

            audioRecord.startRecording()

            check(
                audioRecord.recordingState ==
                    AudioRecord.RECORDSTATE_RECORDING
            ) {
                "Microphone could not start"
            }

            recorder = audioRecord
            running = true

            val currentGeneration = ++generation

            // Higher sensitivity means a lower threshold.
            // Default sensitivity 0.70 maps to 0.35.
            val threshold =
            (1.05f - sensitivity)
            .coerceIn(0.20f, 0.90f)
            _status.value = WakeWordStatus.Listening

            worker = Thread({

                try {

                    processAudio(
                        audioRecord,
                        mel,
                        embedding,
                        wake,
                        threshold,
                        currentGeneration,
                        onWakeWordDetected
                    )

                } catch (e: Exception) {

                    if (
                        running &&
                        generation == currentGeneration
                    ) {
                        Log.e(TAG, "Audio processing failed", e)

                        _status.value =
                            WakeWordStatus.Error(
                                e.message ?: "Audio processing failed"
                            )
                    }

                } finally {

                    runCatching { audioRecord.stop() }
                    runCatching { audioRecord.release() }

                    runCatching { mel.close() }
                    runCatching { embedding.close() }
                    runCatching { wake.close() }

                    if (generation == currentGeneration) {
                        running = false

                        if (
                            _status.value ==
                                WakeWordStatus.Listening
                        ) {
                            _status.value =
                                WakeWordStatus.Stopped
                        }
                    }
                }

            }, "OpenWakeWord-Audio").apply {
                start()
            }

            Log.i(
                TAG,
                "Wake-word engine started. Threshold=$threshold"
            )

            return WakeWordStatus.Listening

        } catch (e: Exception) {

            running = false
            recorder = null

            runCatching { audio?.stop() }
            runCatching { audio?.release() }

            runCatching { melSession?.close() }
            runCatching { embeddingSession?.close() }
            runCatching { wakeSession?.close() }

            Log.e(TAG, "Initialization failed", e)

            return updateStatus(
                WakeWordStatus.Error(
                    e.message ?: "OpenWakeWord initialization failed"
                )
            )
        }
    }

    private fun processAudio(
        audio: AudioRecord,
        melSession: OrtSession,
        embeddingSession: OrtSession,
        wakeSession: OrtSession,
        threshold: Float,
        currentGeneration: Long,
        onWakeWordDetected: () -> Unit
    ) {

        val pcm = ShortArray(CHUNK_SIZE)

        val firstAudio = FloatArray(CHUNK_SIZE)
        val melInput = FloatArray(CHUNK_SIZE + AUDIO_CONTEXT)
        val melBuffer = FloatArray(MEL_FRAMES * MEL_BINS) { 1f }
        val wakeInput = FloatArray(FEATURE_FRAMES * EMBEDDING_SIZE)
        val melName = melSession.inputNames.single()
        val embeddingName = embeddingSession.inputNames.single()
        val wakeName = wakeSession.inputNames.single()
        val firstShape = longArrayOf(1, CHUNK_SIZE.toLong())
        val melShape = longArrayOf(1, melInput.size.toLong())
        val embeddingShape = longArrayOf(1, 76, 32, 1)
        val wakeShape = longArrayOf(1, 16, 96)
        var lastConfidenceLog = 0L

        var lastDetection = 0L
        var processedChunks = 0

        while (
            running &&
            generation == currentGeneration
        ) {

            var offset = 0

            // Accumulate exactly 1280 PCM samples.
            while (offset < CHUNK_SIZE && running) {

                val count = audio.read(
                    pcm,
                    offset,
                    CHUNK_SIZE - offset,
                    AudioRecord.READ_BLOCKING
                )

                if (count < 0) {
                    if (!running) return

                    error("Microphone read failed: $count")
                }

                if (count > 0) {
                    offset += count
                }
            }

            if (!running || offset != CHUNK_SIZE) {
                break
            }

            // Keep the previous 480 samples and preserve PCM amplitude.
            val melOutput = if (processedChunks == 0) {
                for (i in pcm.indices) firstAudio[i] = pcm[i].toFloat()
                predict(melSession, melName, firstAudio, firstShape)
            } else {
                for (i in pcm.indices) melInput[AUDIO_CONTEXT + i] = pcm[i].toFloat()
                predict(melSession, melName, melInput, melShape)
            }
            for (i in 0 until AUDIO_CONTEXT) {
                melInput[i] = pcm[CHUNK_SIZE - AUDIO_CONTEXT + i].toFloat()
            }

            require(
                melOutput.isNotEmpty() &&
                melOutput.size % MEL_BINS == 0
            ) {
                "Unexpected mel output shape"
            }

            // Match Python OpenWakeWord normalization.
            for (i in melOutput.indices) {
                melOutput[i] = melOutput[i] / 10f + 2f
            }

            // Shift in place instead of allocating combined arrays.
            val incoming = minOf(melOutput.size, melBuffer.size)
            val retained = melBuffer.size - incoming
            System.arraycopy(melBuffer, incoming, melBuffer, 0, retained)
            System.arraycopy(melOutput, melOutput.size - incoming, melBuffer, retained, incoming)

            val embedding = predict(
                embeddingSession, embeddingName, melBuffer, embeddingShape
            )

            require(embedding.size == EMBEDDING_SIZE) {
                "Unexpected embedding output shape"
            }

            System.arraycopy(wakeInput, EMBEDDING_SIZE, wakeInput, 0,
                wakeInput.size - EMBEDDING_SIZE)
            embedding.copyInto(wakeInput, wakeInput.size - EMBEDDING_SIZE)
            if (processedChunks < 25) processedChunks++
            if (processedChunks < 25) continue

            val output = predict(wakeSession, wakeName, wakeInput, wakeShape)

            require(output.size == 1) {
                "Unexpected wake-word output shape"
            }

            val confidence = output[0]

            val now = SystemClock.elapsedRealtime()
            if (confidence > 0.10f && now - lastConfidenceLog >= 1000L) {
                lastConfidenceLog = now
                Log.d(TAG, "Confidence: $confidence")
            }

            if (
                confidence >= threshold &&
                now - lastDetection >= 3000L
            ) {

                lastDetection = now

                Log.i(
                    TAG,
                    "WAKE WORD DETECTED! Confidence=$confidence"
                )

                mainHandler.post {

                    if (
                        running &&
                        generation == currentGeneration
                    ) {
                        onWakeWordDetected()
                    }
                }
            }
        }
    }

    private fun updateStatus(
        value: WakeWordStatus
    ): WakeWordStatus {

        _status.value = value
        return value
    }

    @Synchronized
    override fun stop() {

        running = false
        generation++

        runCatching {
            recorder?.stop()
        }

        val activeWorker = worker

        if (activeWorker != Thread.currentThread()) {

            runCatching {
                activeWorker?.join(2000)
            }
        }

        if (activeWorker?.isAlive != true) {
            worker = null
            recorder = null
        }

        if (_status.value == WakeWordStatus.Listening) {
            _status.value = WakeWordStatus.Stopped
        }
    }

    @Synchronized
    override fun release() {

        stop()

        _status.value = WakeWordStatus.Disabled
    }
}
