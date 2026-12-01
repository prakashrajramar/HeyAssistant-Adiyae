package com.heyassistant.ai.voice.wakeword

import android.Manifest
import android.app.Application
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.heyassistant.ai.domain.model.WakeWordStatus
import com.heyassistant.ai.service.WakeWordForegroundService
import com.heyassistant.ai.utils.PermissionHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class PermissionAndWakeWordTest {

    @Test
    fun `porcupine engine honestly reports permission denied and missing key`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val engine = PorcupineWakeWordEngine(app)

        assertFalse(PermissionHelper.hasRecordAudioPermission(app))
        val deniedStatus = engine.start(accessKey = "", sensitivity = 0.6f, onWakeWordDetected = {})
        assertEquals(WakeWordStatus.PermissionDenied, deniedStatus)

        shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO)
        assertTrue(PermissionHelper.hasRecordAudioPermission(app))

        val missingKeyStatus = engine.start(accessKey = "", sensitivity = 0.6f, onWakeWordDetected = {})
        assertEquals(WakeWordStatus.MissingAccessKey, missingKeyStatus)

        val missingModelStatus = engine.start(
            accessKey = "dummy-key-for-asset-check",
            sensitivity = 0.6f,
            onWakeWordDetected = {}
        )
        assertEquals(WakeWordStatus.MissingModelFile, missingModelStatus)
    }

    @Test
    fun `wake word foreground service stops cleanly on ACTION_STOP`() {
        val controller = Robolectric.buildService(
            WakeWordForegroundService::class.java,
            Intent().apply { action = WakeWordForegroundService.ACTION_STOP }
        ).create().startCommand(0, 0)

        assertFalse(WakeWordForegroundService.serviceRunning.value)
        assertEquals(WakeWordStatus.Disabled, WakeWordForegroundService.wakeWordStatus.value)
        controller.destroy()
    }
}
