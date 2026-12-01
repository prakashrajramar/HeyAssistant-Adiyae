package com.heyassistant.ai.voice.recognition

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Wraps Android's SpeechRecognizer on the main thread, reusing a single recognizer instance
 * to avoid repeated initialization overhead and microphone contention.
 */
class AndroidSpeechRecognizerEngine(
    private val context: Context
) : VoiceRecognizer {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val _events = MutableSharedFlow<VoiceRecognitionEvent>(
        replay = 0,
        extraBufferCapacity = 32,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    override val events: Flow<VoiceRecognitionEvent> = _events.asSharedFlow()

    @Volatile
    private var recognizer: SpeechRecognizer? = null

    @Volatile
    private var _isListening: Boolean = false
    override val isListening: Boolean get() = _isListening

    override fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    override fun startListening(languageTag: String) {
        mainHandler.post {
            if (!isAvailable()) {
                _isListening = false
                _events.tryEmit(
                    VoiceRecognitionEvent.Error(
                        code = SpeechRecognizer.ERROR_CLIENT,
                        message = "Speech recognition service is not available on this device."
                    )
                )
                return@post
            }

            ensureInitialized()
            if (_isListening) {
                recognizer?.cancel()
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            }

            _isListening = true
            runCatching {
                recognizer?.startListening(intent)
            }.onFailure { throwable ->
                _isListening = false
                _events.tryEmit(
                    VoiceRecognitionEvent.Error(
                        code = SpeechRecognizer.ERROR_CLIENT,
                        message = throwable.message ?: "Unable to start speech recognition."
                    )
                )
            }
        }
    }

    override fun stopListening() {
        mainHandler.post {
            if (_isListening) {
                runCatching { recognizer?.stopListening() }
            }
        }
    }

    override fun cancel() {
        mainHandler.post {
            _isListening = false
            runCatching { recognizer?.cancel() }
        }
    }

    override fun release() {
        mainHandler.post {
            _isListening = false
            runCatching { recognizer?.destroy() }
            recognizer = null
        }
    }

    private fun ensureInitialized() {
        if (recognizer != null) return
        recognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext).apply {
            setRecognitionListener(listener)
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _events.tryEmit(VoiceRecognitionEvent.ReadyForSpeech)
        }

        override fun onBeginningOfSpeech() {
            _events.tryEmit(VoiceRecognitionEvent.BeginningOfSpeech)
        }

        override fun onRmsChanged(rmsdB: Float) {
            // Android typically reports rmsdB around [-2, 10]
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            _events.tryEmit(VoiceRecognitionEvent.RmsChanged(normalized))
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            _isListening = false
        }

        override fun onError(error: Int) {
            _isListening = false
            val isTimeout = error == SpeechRecognizer.ERROR_NO_MATCH ||
                error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
            _events.tryEmit(
                VoiceRecognitionEvent.Error(
                    code = error,
                    message = mapErrorCode(error),
                    isTimeoutOrNoMatch = isTimeout
                )
            )
        }

        override fun onResults(results: Bundle?) {
            _isListening = false
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val best = matches?.firstOrNull()?.trim().orEmpty()
            if (best.isNotEmpty()) {
                _events.tryEmit(VoiceRecognitionEvent.FinalResult(best))
            } else {
                _events.tryEmit(
                    VoiceRecognitionEvent.Error(
                        code = SpeechRecognizer.ERROR_NO_MATCH,
                        message = "I didn't catch that. Please try speaking again.",
                        isTimeoutOrNoMatch = true
                    )
                )
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val partial = matches?.firstOrNull()?.trim().orEmpty()
            if (partial.isNotEmpty()) {
                _events.tryEmit(VoiceRecognitionEvent.PartialResult(partial))
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    companion object {
        fun mapErrorCode(errorCode: Int): String = when (errorCode) {
            SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error occurred."
            SpeechRecognizer.ERROR_CLIENT -> "Speech recognizer client error."
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
            SpeechRecognizer.ERROR_NETWORK -> "Network error during speech recognition."
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech recognition network timed out."
            SpeechRecognizer.ERROR_NO_MATCH -> "I didn't hear a clear command. Please try again."
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Please wait a moment."
            SpeechRecognizer.ERROR_SERVER -> "Speech recognition server error."
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
            else -> "Speech recognition failed (code $errorCode)."
        }
    }
}
