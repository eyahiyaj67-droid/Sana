package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioPlayer
import com.example.bridge.AndroidActionBridge
import com.example.data.ContactMatch
import com.example.memory.ConversationMemory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Sana", appName)
    }

    @Test
    fun `test conversation memory context retention`() {
        val memory = ConversationMemory()
        memory.rememberContact(ContactMatch(name = "Maa", phoneNumber = "+8801711223344"))
        memory.rememberApp("WhatsApp")

        val summary = memory.getContextSummary()
        assertTrue(summary.contains("Maa"))
        assertTrue(summary.contains("WhatsApp"))
    }

    @Test
    fun `test hya wake word audio synthesis`() {
        val player = AudioPlayer()
        val pcmAudio = player.generateHyaWakeWordAudio(24000)
        assertNotNull(pcmAudio)
        assertTrue("PCM audio length must be non-zero", pcmAudio.isNotEmpty())
    }

    @Test
    fun `test device info action bridge`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bridge = AndroidActionBridge(context)
        val info = bridge.getDeviceInfo()
        assertTrue(info.success)
        assertNotNull(info.message)
    }
}
