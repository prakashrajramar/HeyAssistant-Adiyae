package com.heyassistant.ai.actions

import com.heyassistant.ai.domain.model.PhoneAction
import com.heyassistant.ai.domain.model.SettingsTarget
import com.heyassistant.ai.domain.model.VolumeDirection
import com.heyassistant.ai.domain.model.VolumeStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandParserTest {

    @Test
    fun `parses open app commands`() {
        val action = CommandParser.parse("Open YouTube")
        assertEquals(PhoneAction.OpenApp("YouTube"), action)
    }

    @Test
    fun `parses settings shortcuts`() {
        assertEquals(
            PhoneAction.OpenSettings(SettingsTarget.WIFI),
            CommandParser.parse("open wifi settings")
        )
        assertEquals(
            PhoneAction.OpenSettings(SettingsTarget.GENERAL),
            CommandParser.parse("Open Settings")
        )
    }

    @Test
    fun `parses alarm with am pm and label`() {
        val action = CommandParser.parse("set an alarm for 7:30 pm called Workout")
        assertEquals(PhoneAction.SetAlarm(hour = 19, minute = 30, label = "Workout"), action)
    }

    @Test
    fun `parses timer durations`() {
        val action = CommandParser.parse("set a timer for 5 minutes")
        assertEquals(PhoneAction.SetTimer(durationSeconds = 300, label = null), action)
    }

    @Test
    fun `parses date and time query`() {
        assertEquals(PhoneAction.ReadDateTime, CommandParser.parse("What time is it?"))
    }

    @Test
    fun `parses web search and websites`() {
        assertEquals(
            PhoneAction.WebSearch("Kotlin coroutines"),
            CommandParser.parse("Search Google for Kotlin coroutines")
        )
        assertEquals(
            PhoneAction.OpenWebsite("https://developer.android.com"),
            CommandParser.parse("open website developer.android.com")
        )
    }

    @Test
    fun `parses maps navigation and reminders`() {
        assertEquals(
            PhoneAction.NavigateMaps("Central Park"),
            CommandParser.parse("Navigate to Central Park")
        )
        assertEquals(
            PhoneAction.CreateReminder("buy groceries"),
            CommandParser.parse("Remind me to buy groceries")
        )
    }

    @Test
    fun `sensitive call and sms commands require confirmation`() {
        val call = CommandParser.parse("Call +15551234567") as PhoneAction.CallPhone
        assertTrue(call.requiresConfirmation)
        assertEquals("+15551234567", call.phoneNumberOrContact)

        val sms = CommandParser.parse("Send text to Alex saying I am on my way") as PhoneAction.ComposeSms
        assertTrue(sms.requiresConfirmation)
        assertEquals("Alex", sms.recipient)
        assertEquals("I am on my way", sms.messageBody)
    }

    @Test
    fun `parses volume adjustment commands`() {
        assertEquals(
            PhoneAction.AdjustVolume(VolumeDirection.UP, VolumeStream.MEDIA),
            CommandParser.parse("Turn up the volume")
        )
    }

    @Test
    fun `returns null for conversational AI questions`() {
        assertNull(CommandParser.parse("Explain how Jetpack Compose recomposition works"))
    }
}
