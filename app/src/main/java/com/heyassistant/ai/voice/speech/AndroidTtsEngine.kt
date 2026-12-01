package com.heyassistant.ai.voice.speech

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class AndroidTtsEngine(
    context: Context
) : SpeechSynthesizer, TextToSpeech.OnInitListener {

    private val _isSpeaking = MutableStateFlow(false)
    override val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<TtsVoiceOption>>(emptyList())
    override val availableVoices: StateFlow<List<TtsVoiceOption>> = _availableVoices.asStateFlow()

    private val completionCallbacks = ConcurrentHashMap<String, (String) -> Unit>()

    @Volatile
    private var isInitialized = false

    private var pendingSpeak: (() -> Unit)? = null

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext, this)

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                    if (utteranceId != null) {
                        completionCallbacks.remove(utteranceId)?.invoke(utteranceId)
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                    if (utteranceId != null) {
                        completionCallbacks.remove(utteranceId)?.invoke(utteranceId)
                    }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    _isSpeaking.value = false
                    if (utteranceId != null) {
                        completionCallbacks.remove(utteranceId)?.invoke(utteranceId)
                    }
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    _isSpeaking.value = false
                    if (utteranceId != null) {
                        completionCallbacks.remove(utteranceId)?.invoke(utteranceId)
                    }
                }
            })
            refreshVoices()
            pendingSpeak?.invoke()
            pendingSpeak = null
        }
    }

    private fun refreshVoices() {
        val voices = runCatching {
            tts.voices?.orEmpty()
                ?.filter { !it.isNetworkConnectionRequired }
                ?.sortedWith(compareBy({ it.locale.toLanguageTag() }, { it.name }))
                ?.map { voice ->
                    TtsVoiceOption(
                        name = voice.name,
                        localeTag = voice.locale.toLanguageTag(),
                        label = "${voice.locale.displayName} (${voice.name.takeLast(14)})"
                    )
                }.orEmpty()
        }.getOrDefault(emptyList())
        _availableVoices.value = voices
    }

    override fun speak(
        text: String,
        utteranceId: String,
        languageTag: String,
        voiceName: String,
        speechRate: Float,
        speechPitch: Float,
        onComplete: ((String) -> Unit)?
    ) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            onComplete?.invoke(utteranceId)
            return
        }

        val action = {
            if (onComplete != null) {
                completionCallbacks[utteranceId] = onComplete
            }
            val locale = Locale.forLanguageTag(languageTag)
            val langResult = tts.setLanguage(locale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts.setLanguage(Locale.US)
            }

            if (voiceName.isNotBlank()) {
                val chosenVoice = tts.voices?.firstOrNull { it.name == voiceName }
                if (chosenVoice != null) {
                    tts.voice = chosenVoice
                }
            }

            tts.setSpeechRate(speechRate.coerceIn(0.5f, 2.0f))
            tts.setPitch(speechPitch.coerceIn(0.5f, 2.0f))

            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            }
            _isSpeaking.value = true
            tts.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
            Unit
        }

        if (isInitialized) {
            action()
        } else {
            pendingSpeak = action
        }
    }

    override fun stop() {
        pendingSpeak = null
        completionCallbacks.clear()
        if (isInitialized) {
            runCatching { tts.stop() }
        }
        _isSpeaking.value = false
    }

    override fun release() {
        stop()
        runCatching { tts.shutdown() }
    }
}
