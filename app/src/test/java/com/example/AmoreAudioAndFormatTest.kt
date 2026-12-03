package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.audio.RomanticSynthGenerator
import com.example.ui.components.formatDuration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AmoreAudioAndFormatTest {

    @Test
    fun `formatDuration formats mm_ss accurately`() {
        assertEquals("0:00", formatDuration(0L))
        assertEquals("0:24", formatDuration(24_000L))
        assertEquals("3:05", formatDuration(185_000L))
    }

    @Test
    fun `builtin romantic synth generates valid WAV tracks`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tracks = RomanticSynthGenerator.ensureBuiltInTracks(context)
        assertEquals(3, tracks.size)
        tracks.forEach { (spec, file) ->
            assertTrue("Expected WAV file to exist for ${spec.title}", file.exists())
            assertTrue("Expected WAV file to contain PCM audio bytes", file.length() > 44L)
            val header = file.inputStream().use { input ->
                ByteArray(12).also { input.read(it) }
            }
            assertEquals("RIFF", String(header, 0, 4, Charsets.US_ASCII))
            assertEquals("WAVE", String(header, 8, 4, Charsets.US_ASCII))
        }
    }
}
