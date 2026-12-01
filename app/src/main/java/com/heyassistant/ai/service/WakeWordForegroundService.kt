package com.heyassistant.ai.service

import kotlinx.coroutines.isActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import android.app.KeyguardManager
import android.util.Log
import java.util.Locale
import android.app.Notification
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import com.heyassistant.ai.voice.recognition.AndroidSpeechRecognizerEngine
import com.heyassistant.ai.voice.recognition.VoiceRecognitionEvent
import com.heyassistant.ai.voice.speech.AndroidTtsEngine
import kotlinx.coroutines.async
import kotlinx.coroutines.CoroutineStart
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.heyassistant.ai.HeyAssistantApp
import com.heyassistant.ai.R
import com.heyassistant.ai.domain.model.WakeWordStatus
import com.heyassistant.ai.presentation.MainActivity
import com.heyassistant.ai.utils.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Compliant microphone foreground service for hands-free "Hey Assistant" wake-word listening.
 * Always displays a persistent notification while active and stops immediately when disabled
 * or if required permissions / wake-word assets are unavailable.
 */
class WakeWordForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var commandJob: Job? = null
    private val recognizer by lazy { AndroidSpeechRecognizerEngine(this) }
    private val speaker by lazy { AndroidTtsEngine(this) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopWakeWordAndSelf()
                return START_NOT_STICKY
            }
        }

        if (_serviceRunning.value) return START_STICKY

        ensureNotificationChannel()

        if (!PermissionHelper.hasRecordAudioPermission(this)) {
            _serviceRunning.value = false
            _wakeWordStatus.value = WakeWordStatus.PermissionDenied
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildPersistentNotification("Checking wake-word configuration...")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        val container = (application as HeyAssistantApp).container
        serviceScope.launch {
            val settings = container.settingsRepository.getSettingsOnce()
            if (!settings.wakeWordEnabled) {
                stopWakeWordAndSelf()
                return@launch
            }

        
            val status = container.wakeWordEngine.start(
                accessKey = "",
                sensitivity = settings.wakeWordSensitivity,
                onWakeWordDetected = { onWakeWordTriggered() }
            )
            _wakeWordStatus.value = status

            if (status is WakeWordStatus.Listening) {
                _serviceRunning.value = true
                updateNotification("Listening for \"Hey Assistant\" — tap Stop to pause")
            } else {
                _serviceRunning.value = false
                // Do not keep a microphone foreground service alive if Porcupine failed to start
                container.settingsRepository.setWakeWordEnabled(false)
                stopSelf()
            }
        }

        return START_STICKY
    }

    
private fun onWakeWordTriggered() {

    serviceScope.launch {

        if (commandJob?.isActive == true ||
            !_serviceRunning.value
        ) return@launch

        commandJob = serviceScope.launch {

            val container =
                (application as HeyAssistantApp).container

            val settings =
                container.settingsRepository.getSettingsOnce()

            val commands =
                SafeVoiceCommands(this@WakeWordForegroundService)

            val keyguard =
                getSystemService(KeyguardManager::class.java)

            val initiallyLocked = keyguard.isDeviceLocked

            val exitCommands = setOf(
                "stop",
                "stop listening",
                "goodbye",
                "bye",
                "exit",
                "end conversation",
                "that's all",
                "thank you goodbye"
            )

            container.wakeWordEngine.stop()

            _wakeWordStatus.value = WakeWordStatus.Stopped

            suspend fun speakText(
                text: String,
                languageTag: String = settings.languageTag
                ) {

                updateNotification("Speaking response...")

                try {
                    withTimeoutOrNull(120_000L) {

                        suspendCancellableCoroutine<Unit> { continuation ->

                            speaker.speak(
                                text,
                                "voice-${System.nanoTime()}",
                                settings.languageTag,
                                settings.voiceName,
                                settings.speechRate,
                                settings.speechPitch
                            ) {
                                if (continuation.isActive) {
                                    continuation.resume(Unit)
                                }
                            }
                        }
                    }
                } finally {
                    speaker.stop()
                }

                delay(350)
            }

            try {

                updateNotification("Hey Assistant activated")

                speakText("சொல்லு டா பிரகாஷ்", "ta-IN")

                Log.d(
                    "ContinuousVoice",
                    "Conversation started"
                )

                while (
                    isActive &&
                    _serviceRunning.value &&
                    container.settingsRepository
                        .getSettingsOnce().wakeWordEnabled
                ) {

                    // End the session if the phone's lock state changes.
                    if (keyguard.isDeviceLocked != initiallyLocked) {
                        break
                    }

                    updateNotification("Listening for your question...")

                    val result = async(
                        start = CoroutineStart.UNDISPATCHED
                    ) {

                        withTimeoutOrNull(15_000L) {

                            recognizer.events.first {
                                it is VoiceRecognitionEvent.FinalResult ||
                                it is VoiceRecognitionEvent.Error
                            }
                        }
                    }

                    delay(250)

                    recognizer.startListening(settings.languageTag)

                    val event = result.await()

                    recognizer.cancel()

                    if (event !is VoiceRecognitionEvent.FinalResult) {

                        Log.d(
                            "ContinuousVoice",
                            "No command received. Ending conversation."
                        )

                        break
                    }

                    val input = event.text.trim()

                    if (input.isBlank()) {
                        break
                    }

                    val normalized = input
                        .lowercase(Locale.ROOT)
                        .trimEnd('.', '?', '!', ',')

                    if (normalized in exitCommands) {

                        speakText("Okay, goodbye.")

                        break
                    }

                    if (keyguard.isDeviceLocked != initiallyLocked) {
                        break
                    }

                    updateNotification("Processing your request...")

                    val response = withTimeoutOrNull(210_000L) {

                        commands.execute(input)

                    } ?: "Sorry, the request timed out."

                    if (keyguard.isDeviceLocked != initiallyLocked) {
                        break
                    }

                    speakText(response)

                    Log.d(
                        "ContinuousVoice",
                        "Response completed. Listening again."
                    )

                    // The loop automatically listens for the next question.
                }

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                Log.e(
                    "ContinuousVoice",
                    "Conversation failed",
                    e
                )

            } finally {

                recognizer.cancel()
                speaker.stop()

                Log.d(
                    "ContinuousVoice",
                    "Conversation ended"
                )

                if (
                    isActive &&
                    _serviceRunning.value &&
                    container.settingsRepository
                        .getSettingsOnce().wakeWordEnabled
                ) {

                    val status = container.wakeWordEngine.start(
                        accessKey = "",
                        sensitivity = settings.wakeWordSensitivity,
                        onWakeWordDetected = {
                            onWakeWordTriggered()
                        }
                    )

                    _wakeWordStatus.value = status

                    if (status is WakeWordStatus.Listening) {

                        updateNotification(
                            "Listening for Hey Assistant"
                        )

                    } else {

                        stopSelf()
                    }
                }
            }
        }
    }
}


    private fun stopWakeWordAndSelf() {
        val container = (application as HeyAssistantApp).container
        _serviceRunning.value = false
        commandJob?.cancel()
        container.wakeWordEngine.stop()
        serviceScope.launch {
            container.settingsRepository.setWakeWordEnabled(false)
        }
        _serviceRunning.value = false
        _wakeWordStatus.value = WakeWordStatus.Disabled
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun updateNotification(contentText: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager?.notify(NOTIFICATION_ID, buildPersistentNotification(contentText))
    }

    private fun buildPersistentNotification(contentText: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            REQUEST_OPEN_APP,
            MainActivity.createListenIntent(this, fromWakeWord = false),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            REQUEST_STOP_SERVICE,
            Intent(this, WakeWordForegroundService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_assistant_orb)
            .setContentTitle(getString(R.string.wake_word_notification_title))
            .setContentText(contentText)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppIntent)
            .addAction(0, "Talk Now", openAppIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    private fun ensureNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.wake_word_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.wake_word_channel_desc)
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
        if (manager.getNotificationChannel(CHANNEL_ALERT_ID) == null) {
            val alertChannel = NotificationChannel(
                CHANNEL_ALERT_ID,
                "Wake-Word Activation",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when Hey Assistant hears the wake phrase while in the background."
            }
            manager.createNotificationChannel(alertChannel)
        }
    }

    override fun onDestroy() {
        _serviceRunning.value = false
        commandJob?.cancel()
        recognizer.release()
        speaker.release()
        val container = (application as? HeyAssistantApp)?.container
        container?.wakeWordEngine?.stop()
        _serviceRunning.value = false
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "hey_assistant_wake_word_channel"
        const val CHANNEL_ALERT_ID = "hey_assistant_wake_word_alert"
        const val NOTIFICATION_ID = 4101
        const val ALERT_NOTIFICATION_ID = 4102
        const val ACTION_START = "com.heyassistant.ai.action.START_WAKE_WORD"
        const val ACTION_STOP = "com.heyassistant.ai.action.STOP_WAKE_WORD"

        private const val REQUEST_OPEN_APP = 101
        private const val REQUEST_STOP_SERVICE = 102
        private const val REQUEST_OPEN_WAKE = 103

        private val _serviceRunning = MutableStateFlow(false)
        val serviceRunning: StateFlow<Boolean> = _serviceRunning.asStateFlow()

        private val _wakeWordStatus = MutableStateFlow<WakeWordStatus>(WakeWordStatus.Disabled)
        val wakeWordStatus: StateFlow<WakeWordStatus> = _wakeWordStatus.asStateFlow()

        private val _wakeWordDetections = MutableSharedFlow<Long>(extraBufferCapacity = 8)
        val wakeWordDetections: SharedFlow<Long> = _wakeWordDetections.asSharedFlow()

        fun start(context: Context) {
            val intent = Intent(context, WakeWordForegroundService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, WakeWordForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.stopService(intent)
            _serviceRunning.value = false
            _wakeWordStatus.value = WakeWordStatus.Disabled
        }

        fun updateExternalStatus(status: WakeWordStatus) {
            _wakeWordStatus.value = status
        }
    }
}