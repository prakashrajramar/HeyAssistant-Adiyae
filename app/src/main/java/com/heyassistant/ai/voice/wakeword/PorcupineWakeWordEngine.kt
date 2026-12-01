package com.heyassistant.ai.voice.wakeword

import ai.picovoice.porcupine.PorcupineException
import ai.picovoice.porcupine.PorcupineManager
import ai.picovoice.porcupine.PorcupineManagerCallback
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.heyassistant.ai.BuildConfig
import com.heyassistant.ai.domain.model.WakeWordStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Integrates Picovoice Porcupine 4.x for on-device "Hey Assistant" wake-word detection.
 *
 * Strictly validates that both a Picovoice AccessKey and the custom .ppn keyword asset
 * exist before claiming active detection. Never fakes wake-word availability.
 */
class PorcupineWakeWordEngine(
    private val context: Context
) : WakeWordEngine {

    private val _status = MutableStateFlow<WakeWordStatus>(WakeWordStatus.Disabled)
    override val status: StateFlow<WakeWordStatus> = _status.asStateFlow()

    @Volatile
    private var porcupineManager: PorcupineManager? = null

    override fun hasCustomKeywordAsset(): Boolean {
        val assetName = BuildConfig.WAKE_WORD_ASSET_NAME
        return runCatching {
            context.assets.open(assetName).use { true }
        }.getOrDefault(false)
    }

    override fun start(
        accessKey: String,
        sensitivity: Float,
        onWakeWordDetected: () -> Unit
    ): WakeWordStatus {
        val hasMicPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasMicPermission) {
            _status.value = WakeWordStatus.PermissionDenied
            return _status.value
        }

        if (accessKey.isBlank()) {
            _status.value = WakeWordStatus.MissingAccessKey
            return _status.value
        }

        if (!hasCustomKeywordAsset()) {
            _status.value = WakeWordStatus.MissingModelFile
            return _status.value
        }

        stop()

        return try {
            val callback = PorcupineManagerCallback { keywordIndex ->
                if (keywordIndex == 0) {
                    onWakeWordDetected()
                }
            }

            val manager = PorcupineManager.Builder()
                .setAccessKey(accessKey.trim())
                .setKeywordPaths(arrayOf(BuildConfig.WAKE_WORD_ASSET_NAME))
                .setSensitivity(sensitivity.coerceIn(0.1f, 0.95f))
                .build(context.applicationContext, callback)

            manager.start()
            porcupineManager = manager
            _status.value = WakeWordStatus.Listening
            WakeWordStatus.Listening
        } catch (e: PorcupineException) {
            releaseInternal()
            val status = WakeWordStatus.Error(e.message ?: "Porcupine initialization failed.")
            _status.value = status
            status
        } catch (t: Throwable) {
            releaseInternal()
            val status = WakeWordStatus.Error(t.message ?: "Unexpected wake-word engine error.")
            _status.value = status
            status
        }
    }

    override fun stop() {
        releaseInternal()
        if (_status.value is WakeWordStatus.Listening) {
            _status.value = WakeWordStatus.Stopped
        }
    }

    override fun release() {
        releaseInternal()
        _status.value = WakeWordStatus.Disabled
    }

    private fun releaseInternal() {
        val manager = porcupineManager ?: return
        porcupineManager = null
        runCatching { manager.stop() }
        runCatching { manager.delete() }
    }
}
