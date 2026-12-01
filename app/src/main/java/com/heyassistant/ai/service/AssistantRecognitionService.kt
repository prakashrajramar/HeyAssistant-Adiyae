
package com.heyassistant.ai.service

import android.content.Intent
import android.speech.RecognitionService
import android.speech.SpeechRecognizer
import android.util.Log

class AssistantRecognitionService : RecognitionService() {

    override fun onStartListening(
        recognizerIntent: Intent?,
        listener: Callback?
    ) {
        Log.d(
            "AssistantRecognition",
            "Recognition service requested"
        )

        listener?.error(
            SpeechRecognizer.ERROR_CLIENT
        )
    }

    override fun onStopListening(
        listener: Callback?
    ) {
        Log.d(
            "AssistantRecognition",
            "Stop listening requested"
        )
    }

    override fun onCancel(
        listener: Callback?
    ) {
        Log.d(
            "AssistantRecognition",
            "Recognition cancelled"
        )
    }
}
