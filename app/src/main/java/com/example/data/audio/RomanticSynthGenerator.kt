package com.example.data.audio

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

data class BuiltInMelodySpec(
    val fileName: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val progression: List<DoubleArray>,
    val tempoSecondsPerBeat: Double,
    val warmPadMix: Double
)

/**
 * Generates lush, warm, polyphonic romantic piano/harp-pad WAV compositions locally
 * so the user enjoys real playable romantic music out of the box without network dependencies.
 */
object RomanticSynthGenerator {

    private const val SAMPLE_RATE = 22050

    private val specs = listOf(
        BuiltInMelodySpec(
            fileName = "moonlight_rose.wav",
            title = "Moonlight Rose Serenade",
            artist = "Amore Ensemble",
            durationMs = 24000L,
            // Warm Fmaj7 -> Dm7 -> Bbmaj7 -> Csus4 -> C romantic progression
            progression = listOf(
                doubleArrayOf(174.61, 220.00, 261.63, 329.63, 440.00),
                doubleArrayOf(146.83, 220.00, 261.63, 349.23, 523.25),
                doubleArrayOf(116.54, 174.61, 220.00, 293.66, 349.23),
                doubleArrayOf(130.81, 196.00, 261.63, 329.63, 392.00)
            ),
            tempoSecondsPerBeat = 0.75,
            warmPadMix = 0.35
        ),
        BuiltInMelodySpec(
            fileName = "velvet_heartbeat.wav",
            title = "Velvet Heartbeat",
            artist = "Amore Nocturne",
            durationMs = 24000L,
            // Gentle Am9 -> Fmaj7 -> Cmaj7 -> G6 dreaming progression
            progression = listOf(
                doubleArrayOf(110.00, 164.81, 246.94, 261.63, 329.63),
                doubleArrayOf(87.31, 174.61, 220.00, 261.63, 329.63),
                doubleArrayOf(130.81, 196.00, 246.94, 329.63, 392.00),
                doubleArrayOf(98.00, 146.83, 220.00, 246.94, 293.66)
            ),
            tempoSecondsPerBeat = 0.75,
            warmPadMix = 0.42
        ),
        BuiltInMelodySpec(
            fileName = "eternal_waltz.wav",
            title = "Eternal Waltz in Bloom",
            artist = "Amore Strings",
            durationMs = 24000L,
            // Tender Ebmaj7 -> Cm9 -> Abmaj7 -> Bb7sus4 waltz feel
            progression = listOf(
                doubleArrayOf(155.56, 233.08, 293.66, 349.23, 466.16),
                doubleArrayOf(130.81, 196.00, 233.08, 293.66, 392.00),
                doubleArrayOf(103.83, 155.56, 207.65, 246.94, 311.13),
                doubleArrayOf(116.54, 174.61, 233.08, 293.66, 349.23)
            ),
            tempoSecondsPerBeat = 0.75,
            warmPadMix = 0.38
        )
    )

    fun ensureBuiltInTracks(context: Context): List<Pair<BuiltInMelodySpec, File>> {
        val musicDir = File(context.filesDir, "builtin_music").apply { mkdirs() }
        return specs.map { spec ->
            val outFile = File(musicDir, spec.fileName)
            if (!outFile.exists() || outFile.length() < 1024L) {
                synthesizeWavFile(spec, outFile)
            }
            spec to outFile
        }
    }

    private fun synthesizeWavFile(spec: BuiltInMelodySpec, target: File) {
        val totalSeconds = spec.durationMs / 1000.0
        val totalSamples = (SAMPLE_RATE * totalSeconds).toInt()
        val pcm = ShortArray(totalSamples)

        val chordDurationSec = totalSeconds / (spec.progression.size * 2) // 2 cycles of progression
        val fadeSamples = (SAMPLE_RATE * 1.2).toInt()

        for (i in 0 until totalSamples) {
            val t = i / SAMPLE_RATE.toDouble()
            val chordIndexTotal = (t / chordDurationSec).toInt()
            val chord = spec.progression[chordIndexTotal % spec.progression.size]
            val localT = t - chordIndexTotal * chordDurationSec

            // Soft sustained pad chord
            var padSample = 0.0
            for (noteIdx in 0..2) {
                val freq = chord[noteIdx]
                val swell = (1.0 - exp(-localT * 3.2)) * exp(-localT * 0.25)
                padSample += sin(2.0 * PI * freq * t) * 0.55 * swell
                padSample += sin(2.0 * PI * (freq * 2.0) * t) * 0.14 * swell
            }
            padSample /= 3.0

            // Delicate arpeggiated harp/piano melody over the chord
            val arpInterval = spec.tempoSecondsPerBeat * 0.5
            val arpStep = (localT / arpInterval).toInt()
            val arpLocalT = localT - arpStep * arpInterval
            val arpFreq = chord[arpStep % chord.size] * (if (arpStep % 2 == 1) 2.0 else 1.0)
            val pluckEnv = (1.0 - exp(-arpLocalT * 45.0)) * exp(-arpLocalT * 2.8)
            val harpSample = (
                sin(2.0 * PI * arpFreq * t) * 0.70 +
                    sin(2.0 * PI * (arpFreq * 2.0) * t) * 0.20 +
                    sin(2.0 * PI * (arpFreq * 3.0) * t) * 0.08
                ) * pluckEnv

            // Gentle sub-bass warmth
            val bassEnv = (1.0 - exp(-localT * 5.0)) * exp(-localT * 0.35)
            val bassSample = sin(2.0 * PI * (chord[0] * 0.5) * t) * 0.35 * bassEnv

            var mixed = padSample * spec.warmPadMix + harpSample * 0.48 + bassSample * 0.28

            // Smooth overall fade-in and fade-out for seamless loop playback
            val envelope = when {
                i < fadeSamples -> i.toDouble() / fadeSamples
                i > totalSamples - fadeSamples -> (totalSamples - i).toDouble() / fadeSamples
                else -> 1.0
            }
            mixed *= envelope

            val clamped = (mixed * 21000.0).coerceIn(-32767.0, 32767.0)
            pcm[i] = clamped.toInt().toShort()
        }

        writeWav(target, pcm, SAMPLE_RATE)
    }

    private fun writeWav(file: File, pcm: ShortArray, sampleRate: Int) {
        val dataSize = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // AudioFormat = PCM
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // ByteRate
            putShort(2) // BlockAlign
            putShort(16) // BitsPerSample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        val pcmBytes = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (sample in pcm) {
            pcmBytes.putShort(sample)
        }

        FileOutputStream(file).use { fos ->
            fos.write(header)
            fos.write(pcmBytes.array())
        }
    }
}
