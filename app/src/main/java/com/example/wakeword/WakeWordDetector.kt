package com.example.wakeword

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

class WakeWordDetector(
    private val context: Context,
    private val onWakeWord: () -> Unit,
    private val onCommandReceived: ((String) -> Unit)? = null
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var isListening = false
    private val scope = CoroutineScope(Dispatchers.Main)

    private val _isWakeWordActive = MutableStateFlow(false)
    val isWakeWordActive = _isWakeWordActive.asStateFlow()

    private var customWakeWord = "hey sana"

    fun setWakeWord(word: String) {
        customWakeWord = word.trim().lowercase(Locale.ROOT)
    }

    fun startListening() {
        if (isListening) return
        mainHandler.post {
            initRecognizer()
            startListeningInternal()
        }
    }

    private fun initRecognizer() {
        if (speechRecognizer != null) return
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            Log.w("WakeWordDetector", "Speech recognition not available on device")
            return
        }

        try {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isWakeWordActive.value = true
                    }

                    override fun onBeginningOfSpeech() {}

                    override fun onRmsChanged(rmsdB: Float) {}

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {}

                    override fun onError(error: Int) {
                        Log.d("WakeWordDetector", "SpeechRecognizer error: $error")
                        // Automatically restart listening if wake word is active
                        if (isListening) {
                            mainHandler.postDelayed({
                                if (isListening) startListeningInternal()
                            }, 500)
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        if (!matches.isNullOrEmpty()) {
                            processMatches(matches)
                        }
                        if (isListening) {
                            startListeningInternal()
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        if (!matches.isNullOrEmpty()) {
                            processMatches(matches)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
        } catch (e: Exception) {
            Log.e("WakeWordDetector", "Failed to create SpeechRecognizer", e)
        }
    }

    private fun processMatches(matches: List<String>) {
        for (raw in matches) {
            val text = raw.lowercase(Locale.ROOT)
            if (isWakeWordMatch(text)) {
                Log.d("WakeWordDetector", "Wake word detected in: $text")
                scope.launch {
                    onWakeWord()
                }
                // Check if command was spoken in same utterance (e.g. "Hey Sana WhatsApp kholo")
                val commandAfterWake = extractCommandAfterWake(text)
                if (!commandAfterWake.isNullOrBlank()) {
                    onCommandReceived?.invoke(commandAfterWake)
                }
                return
            }
        }
    }

    private fun isWakeWordMatch(text: String): Boolean {
        val clean = text.trim()
        val wakeKeywords = listOf(
            "hey sana", "hay sana", "hi sana", "hello sana", "sana", "shana", "shanna", "sahana",
            "হে সানা", "সানা", "এই সানা", "শানা",
            "हे साना", "हे सना", "साना", "सना",
            customWakeWord
        )
        return wakeKeywords.any { clean.contains(it) }
    }

    private fun extractCommandAfterWake(text: String): String? {
        val wakeKeywords = listOf("hey sana", "hay sana", "hi sana", "sana", "হে সানা", "সানা", "হে সানা", "साना")
        for (kw in wakeKeywords) {
            val idx = text.indexOf(kw)
            if (idx >= 0) {
                val after = text.substring(idx + kw.length).trim()
                if (after.length > 2) return after
            }
        }
        return null
    }

    private fun startListeningInternal() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) return
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            }
            speechRecognizer?.startListening(intent)
            isListening = true
        } catch (e: Exception) {
            Log.e("WakeWordDetector", "Error starting listening", e)
        }
    }

    fun stopListening() {
        isListening = false
        _isWakeWordActive.value = false
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            } catch (_: Exception) {}
            speechRecognizer = null
        }
    }
}
