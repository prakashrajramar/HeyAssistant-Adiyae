package com.heyassistant.ai.voice.wakeword

import com.heyassistant.ai.domain.model.WakeWordStatus
import kotlinx.coroutines.flow.StateFlow

interface WakeWordEngine {
    val status: StateFlow<WakeWordStatus>
    fun hasCustomKeywordAsset(): Boolean
    fun start(
        accessKey: String,
        sensitivity: Float,
        onWakeWordDetected: () -> Unit
    ): WakeWordStatus
    fun stop()
    fun release()
}
