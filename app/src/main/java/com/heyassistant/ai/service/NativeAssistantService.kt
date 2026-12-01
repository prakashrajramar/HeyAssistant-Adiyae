package com.heyassistant.ai.service

import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSessionService
import android.service.voice.VoiceInteractionSession
import android.content.Context
import android.os.Bundle
import android.app.KeyguardManager
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.heyassistant.ai.presentation.MainActivity

class NativeAssistantService : VoiceInteractionService()
class NativeAssistantSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession = NativeAssistantSession(this)
}
class NativeAssistantSession(private val ctx: Context) : VoiceInteractionSession(ctx) {
    override fun onCreateContentView(): View = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(32, 32, 32, 32)
        addView(TextView(ctx).apply { text = "Hey Assistant"; textSize = 24f })
        addView(Button(ctx).apply {
            text = "Open assistant"
            setOnClickListener {
                val keyguard = ctx.getSystemService(KeyguardManager::class.java)
                if (keyguard.isDeviceLocked) {
                    text = "Unlock your phone first"
                } else {
                    runCatching { startAssistantActivity(MainActivity.createListenIntent(ctx, false)) }
                        .onSuccess { hide() }
                        .onFailure { text = "Open HeyAssistant from your launcher" }
                }
            }
        })
    }
}
