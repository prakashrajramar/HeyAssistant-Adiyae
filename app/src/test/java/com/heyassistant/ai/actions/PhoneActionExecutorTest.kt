package com.heyassistant.ai.actions

import android.app.Application
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.heyassistant.ai.actions.alarm.AlarmHandler
import com.heyassistant.ai.actions.app.AppLaunchHandler
import com.heyassistant.ai.actions.navigation.NavigationHandler
import com.heyassistant.ai.actions.phone.PhoneAndSettingsHandler
import com.heyassistant.ai.domain.model.ActionExecutionResult
import com.heyassistant.ai.domain.model.PhoneAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class PhoneActionExecutorTest {

    private lateinit var app: Application
    private lateinit var executor: PhoneActionExecutor

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        executor = PhoneActionExecutor(
            appLaunchHandler = AppLaunchHandler(app),
            alarmHandler = AlarmHandler(app),
            navigationHandler = NavigationHandler(app),
            phoneAndSettingsHandler = PhoneAndSettingsHandler(app)
        )
    }

    @Test
    fun `read date time succeeds immediately`() {
        val result = executor.execute(PhoneAction.ReadDateTime)
        assertTrue(result is ActionExecutionResult.Success)
        assertTrue((result as ActionExecutionResult.Success).spokenMessage.startsWith("It is "))
    }

    @Test
    fun `call phone requires confirmation before launching dialer`() {
        val unconfirmed = executor.execute(PhoneAction.CallPhone("+15551234567"), confirmed = false)
        assertTrue(unconfirmed is ActionExecutionResult.NeedsConfirmation)

        val confirmed = executor.execute(PhoneAction.CallPhone("+15551234567"), confirmed = true)
        assertTrue(confirmed is ActionExecutionResult.Success)

        val nextIntent = shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_DIAL, nextIntent.action)
    }

    @Test
    fun `open website rejects non-http schemes`() {
        val result = executor.execute(PhoneAction.OpenWebsite("javascript:alert(1)"))
        assertTrue(result is ActionExecutionResult.Failure)
    }
}
