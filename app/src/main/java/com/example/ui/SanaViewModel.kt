package com.example.ui

import android.app.Application
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlayer
import com.example.audio.AudioRecorder
import com.example.bridge.AndroidActionBridge
import com.example.data.ActionResult
import com.example.data.AssistantState
import com.example.data.ChatMessage
import com.example.data.GeminiLiveService
import com.example.data.MessageSender
import com.example.data.ToolCall
import com.example.memory.ConversationMemory
import com.example.service.SanaWakeWordService
import com.example.wakeword.WakeWordDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

class SanaViewModel(application: Application) : AndroidViewModel(application) {

    val memory = ConversationMemory()
    val actionBridge = AndroidActionBridge(application)
    val geminiService = GeminiLiveService(actionBridge, memory)
    private val audioRecorder = AudioRecorder(application)
    private val audioPlayer = AudioPlayer()

    private val _assistantState = MutableStateFlow(AssistantState.IDLE)
    val assistantState = _assistantState.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages = _messages.asStateFlow()

    private val _currentTranscript = MutableStateFlow("")
    val currentTranscript = _currentTranscript.asStateFlow()

    private val _audioAmplitude = MutableStateFlow(0f)
    val audioAmplitude = _audioAmplitude.asStateFlow()

    private val _isHandsFreeActive = MutableStateFlow(true)
    val isHandsFreeActive = _isHandsFreeActive.asStateFlow()

    private val _isBackgroundServiceActive = MutableStateFlow(false)
    val isBackgroundServiceActive = _isBackgroundServiceActive.asStateFlow()

    private val _lastAction = MutableStateFlow<ActionResult?>(null)
    val lastAction = _lastAction.asStateFlow()

    private val recordedAudioBuffer = ByteArrayOutputStream()

    private var wakeWordDetector: WakeWordDetector? = null

    init {
        initWakeWord()
        viewModelScope.launch {
            audioRecorder.audioAmplitude.collect { amp ->
                if (_assistantState.value == AssistantState.LISTENING) {
                    _audioAmplitude.value = amp
                }
            }
        }

        // Add welcome message
        addMessage(
            ChatMessage(
                sender = MessageSender.SANA,
                text = "Hello! I am Sana, your AI voice assistant. Say 'Hey Sana' or tap the mic to speak in Bengali, Hindi, English, or any language."
            )
        )
    }

    private fun initWakeWord() {
        wakeWordDetector = WakeWordDetector(
            context = getApplication(),
            onWakeWord = {
                onWakeWordTriggered()
            },
            onCommandReceived = { command ->
                processDirectCommand(command)
            }
        )
        if (_isHandsFreeActive.value) {
            wakeWordDetector?.startListening()
        }
    }

    fun onWakeWordTriggered() {
        viewModelScope.launch(Dispatchers.Main) {
            // Instant interruption of any previous speech
            audioPlayer.interrupt()

            // 1. Play ONLY "হ্যাঁ" wake-word acknowledgment audio
            _assistantState.value = AssistantState.SPEAKING
            val hyaAudio = audioPlayer.generateHyaWakeWordAudio()
            audioPlayer.playChunk(hyaAudio)

            // Add visual acknowledgment
            addMessage(
                ChatMessage(
                    sender = MessageSender.SANA,
                    text = "হ্যাঁ"
                )
            )

            // 2. Immediately start listening for the user's command
            startListening()
        }
    }

    fun startListening() {
        if (_assistantState.value == AssistantState.LISTENING) return

        // Stop any current playback (Interruption support)
        audioPlayer.interrupt()
        _assistantState.value = AssistantState.LISTENING
        _currentTranscript.value = ""
        recordedAudioBuffer.reset()

        val started = audioRecorder.startRecording { chunk ->
            recordedAudioBuffer.write(chunk, 0, chunk.size)
        }

        if (!started) {
            _assistantState.value = AssistantState.ERROR
            addMessage(
                ChatMessage(
                    sender = MessageSender.SYSTEM,
                    text = "Microphone permission is required to listen. Please allow microphone access."
                )
            )
        }
    }

    fun stopListeningAndSend(manualPrompt: String? = null) {
        if (_assistantState.value != AssistantState.LISTENING && manualPrompt.isNullOrBlank()) return

        audioRecorder.stopRecording()
        val audioBytes = recordedAudioBuffer.toByteArray()
        val prompt = manualPrompt?.trim() ?: _currentTranscript.value.trim()

        if (prompt.isBlank() && audioBytes.isEmpty()) {
            _assistantState.value = AssistantState.IDLE
            return
        }

        val userText = if (prompt.isNotBlank()) prompt else "Voice command received"
        addMessage(
            ChatMessage(
                sender = MessageSender.USER,
                text = userText,
                audioPcm = if (audioBytes.isNotEmpty()) audioBytes else null
            )
        )

        processPrompt(userText, if (audioBytes.isNotEmpty()) audioBytes else null)
    }

    fun processDirectCommand(command: String) {
        val clean = command.trim()
        if (clean.isBlank()) return

        audioRecorder.stopRecording()
        audioPlayer.interrupt()

        addMessage(
            ChatMessage(
                sender = MessageSender.USER,
                text = clean
            )
        )
        processPrompt(clean, null)
    }

    private fun processPrompt(userText: String, audioBytes: ByteArray?) {
        _assistantState.value = AssistantState.PROCESSING
        _currentTranscript.value = ""

        viewModelScope.launch {
            try {
                _assistantState.value = AssistantState.SPEAKING
                val responseText = geminiService.processUserSpeech(
                    userText = userText,
                    audioInputPcm = audioBytes,
                    onAudioChunkReceived = { pcmChunk ->
                        _assistantState.value = AssistantState.SPEAKING
                        audioPlayer.playChunk(pcmChunk)
                    },
                    onToolExecuted = { toolCall, result ->
                        _lastAction.value = result
                        addMessage(
                            ChatMessage(
                                sender = MessageSender.SYSTEM,
                                text = "Action executed: ${result.message}",
                                toolCall = toolCall,
                                toolResult = result.message
                            )
                        )
                    }
                )

                addMessage(
                    ChatMessage(
                        sender = MessageSender.SANA,
                        text = responseText
                    )
                )
                _assistantState.value = AssistantState.IDLE
            } catch (e: Exception) {
                Log.e("SanaViewModel", "Error processing speech", e)
                _assistantState.value = AssistantState.ERROR
                addMessage(
                    ChatMessage(
                        sender = MessageSender.SYSTEM,
                        text = "An error occurred: ${e.message}"
                    )
                )
            } finally {
                if (_isHandsFreeActive.value) {
                    wakeWordDetector?.startListening()
                }
            }
        }
    }

    fun interruptAndSilence() {
        audioPlayer.interrupt()
        audioRecorder.stopRecording()
        _assistantState.value = AssistantState.IDLE
        addMessage(
            ChatMessage(
                sender = MessageSender.SYSTEM,
                text = "Playback stopped."
            )
        )
    }

    fun toggleHandsFree(enable: Boolean) {
        _isHandsFreeActive.value = enable
        if (enable) {
            wakeWordDetector?.startListening()
        } else {
            wakeWordDetector?.stopListening()
        }
    }

    fun toggleBackgroundService(enable: Boolean) {
        val app = getApplication<Application>()
        val serviceIntent = Intent(app, SanaWakeWordService::class.java)

        if (enable) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                app.startForegroundService(serviceIntent)
            } else {
                app.startService(serviceIntent)
            }
            _isBackgroundServiceActive.value = true
        } else {
            app.stopService(serviceIntent)
            _isBackgroundServiceActive.value = false
        }
    }

    fun setCustomApiKey(key: String) {
        geminiService.setCustomApiKey(key)
    }

    private fun addMessage(msg: ChatMessage) {
        _messages.value = _messages.value + msg
    }

    fun clearHistory() {
        _messages.value = emptyList()
        memory.clear()
    }

    override fun onCleared() {
        super.onCleared()
        audioRecorder.stopRecording()
        audioPlayer.stop()
        wakeWordDetector?.stopListening()
    }
}
