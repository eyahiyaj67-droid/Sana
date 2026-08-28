package com.example.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

class AudioRecorder(private val context: Context) {

    private var audioRecord: AudioRecord? = null
    private val isRecording = AtomicBoolean(false)
    private var recordJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    private val _audioAmplitude = MutableStateFlow(0f)
    val audioAmplitude = _audioAmplitude.asStateFlow()

    private val _isSpeakingDetected = MutableStateFlow(false)
    val isSpeakingDetected = _isSpeakingDetected.asStateFlow()

    fun startRecording(
        sampleRate: Int = 16000,
        onAudioChunk: (ByteArray) -> Unit
    ): Boolean {
        if (isRecording.get()) return true

        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) {
            Log.e("AudioRecorder", "RECORD_AUDIO permission missing")
            return false
        }

        try {
            val minBufferSize = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferSize = (minBufferSize * 2).coerceAtLeast(2048)

            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )

            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                Log.e("AudioRecorder", "AudioRecord failed to initialize")
                return false
            }

            audioRecord?.startRecording()
            isRecording.set(true)

            recordJob = scope.launch {
                val buffer = ByteArray(2048)
                while (isActive && isRecording.get()) {
                    val read = audioRecord?.read(buffer, 0, buffer.size) ?: -1
                    if (read > 0) {
                        val chunk = buffer.copyOf(read)
                        val amp = calculateRms(chunk)
                        _audioAmplitude.value = amp
                        _isSpeakingDetected.value = amp > 0.08f
                        onAudioChunk(chunk)
                    }
                }
            }
            return true
        } catch (e: SecurityException) {
            Log.e("AudioRecorder", "SecurityException during recording", e)
            return false
        } catch (e: Exception) {
            Log.e("AudioRecorder", "Exception starting recording", e)
            return false
        }
    }

    private fun calculateRms(buffer: ByteArray): Float {
        var sum = 0.0
        val shortCount = buffer.size / 2
        if (shortCount == 0) return 0f

        for (i in 0 until shortCount) {
            val byte1 = buffer[i * 2].toInt()
            val byte2 = buffer[i * 2 + 1].toInt()
            val sample = (byte1 and 0xFF) or (byte2 shl 8)
            val sampleShort = sample.toShort()
            sum += sampleShort * sampleShort
        }
        val rms = sqrt(sum / shortCount)
        return (rms / 32767.0).toFloat().coerceIn(0f, 1f)
    }

    fun stopRecording() {
        isRecording.set(false)
        recordJob?.cancel()
        try {
            audioRecord?.stop()
            audioRecord?.release()
        } catch (_: Exception) {}
        audioRecord = null
        _audioAmplitude.value = 0f
        _isSpeakingDetected.value = false
    }

    fun isRecording(): Boolean = isRecording.get()
}
