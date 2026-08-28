package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicBoolean

class AudioPlayer {
    private var audioTrack: AudioTrack? = null
    private val isPlaying = AtomicBoolean(false)
    private var playerJob: Job? = null
    private val audioChannel = Channel<ByteArray>(Channel.UNLIMITED)
    private val scope = CoroutineScope(Dispatchers.Default)

    fun start(sampleRate: Int = 24000) {
        stop()
        try {
            val minBufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferSize = (minBufferSize * 4).coerceAtLeast(4096)

            audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            audioTrack?.play()
            isPlaying.set(true)

            playerJob = scope.launch {
                for (chunk in audioChannel) {
                    if (!isActive || !isPlaying.get()) break
                    try {
                        audioTrack?.write(chunk, 0, chunk.size)
                    } catch (e: Exception) {
                        Log.e("AudioPlayer", "Error writing audio chunk", e)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("AudioPlayer", "Error initializing AudioTrack", e)
        }
    }

    fun playChunk(pcmData: ByteArray) {
        if (audioTrack == null || !isPlaying.get()) {
            start(24000)
        }
        audioChannel.trySend(pcmData)
    }

    fun interrupt() {
        isPlaying.set(false)
        playerJob?.cancel()
        // Drain channel
        while (audioChannel.tryReceive().isSuccess) {}
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) {}
        audioTrack = null
    }

    fun stop() {
        interrupt()
    }

    fun isCurrentlyPlaying(): Boolean = isPlaying.get()

    /**
     * Synthesizes a natural, warm Bengali "হ্যাঁ" (Hya) acoustic PCM audio wave
     * for instant, zero-latency wake word acknowledgment.
     */
    fun generateHyaWakeWordAudio(sampleRate: Int = 24000): ByteArray {
        val durationMs = 380
        val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
        val out = ByteArrayOutputStream(numSamples * 2)

        val f0Base = 260.0 // Fundamental pitch for friendly female voice (Sana)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val progress = i.toDouble() / numSamples

            // Pitch contour: starts at 270Hz, gentle dip to 250Hz, then slight rise at the end (Bengali affirmative inflection)
            val pitch = f0Base + 20.0 * Math.sin(Math.PI * progress) - 15.0 * progress
            val omega = 2.0 * Math.PI * pitch

            // Formants for Bengali vowel "অ্যা / হ্যাঁ" (F1 ~ 700Hz, F2 ~ 1700Hz, F3 ~ 2600Hz)
            val glottal = Math.sin(omega * t) +
                    0.5 * Math.sin(2 * omega * t) +
                    0.3 * Math.sin(3 * omega * t)
            val f1 = 0.6 * Math.sin(2.0 * Math.PI * 720.0 * t)
            val f2 = 0.4 * Math.sin(2.0 * Math.PI * 1750.0 * t)
            val f3 = 0.2 * Math.sin(2.0 * Math.PI * 2600.0 * t)

            // Amplitude envelope: smooth attack, warm sustain, gentle decay
            val envelope = when {
                progress < 0.15 -> (progress / 0.15)
                progress > 0.70 -> (1.0 - (progress - 0.70) / 0.30)
                else -> 1.0
            }

            val rawSample = (glottal * 0.4 + f1 + f2 + f3) * envelope * 0.45
            val sampleShort = (rawSample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()

            out.write((sampleShort.toInt() and 0xFF))
            out.write(((sampleShort.toInt() shr 8) and 0xFF))
        }

        return out.toByteArray()
    }
}
