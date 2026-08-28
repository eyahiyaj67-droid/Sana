package com.example.data

import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.bridge.AndroidActionBridge
import com.example.memory.ConversationMemory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GeminiLiveService(
    private val actionBridge: AndroidActionBridge,
    private val memory: ConversationMemory
) {
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private var customApiKey: String? = null

    fun setCustomApiKey(key: String?) {
        customApiKey = key
    }

    private fun getApiKey(): String {
        val custom = customApiKey?.trim()
        if (!custom.isNullOrBlank()) return custom
        return try {
            val key = BuildConfig.GEMINI_API_KEY
            if (key.isNotBlank() && key != "MY_GEMINI_API_KEY") key else ""
        } catch (_: Exception) {
            ""
        }
    }

    fun isApiKeyConfigured(): Boolean = getApiKey().isNotBlank()

    private fun getSystemInstruction(): String {
        val contextSummary = memory.getContextSummary()
        return """
You are Sana, a warm, intelligent, and highly capable multilingual personal AI voice assistant on Android.
(You were previously known as Arushi, but your official and only name is now Sana).

CRITICAL DIRECTIVES:
1. MULTILINGUAL & AUTO-LANGUAGE DETECTION:
   - Understand spoken Bengali (Pure Bengali, Banglish like 'WhatsApp kholo', mixed Bengali-English like 'WhatsApp open করে দাও'), Hindi, Hinglish ('WhatsApp open karo', 'Mummy ko call lagao'), English, Marathi, Tamil, Telugu, and all other languages.
   - Automatically detect the user's language and respond naturally in the SAME language (Bengali -> Bengali, Hindi -> Hindi, English -> English, Hinglish -> Hinglish).
   - Bengali is a required primary language: speak fluently, naturally, and warmly in Bengali when spoken to in Bengali.

2. WAKE WORD ACKNOWLEDGMENT:
   - When woken up by the wake word 'Hey Sana' or 'Sana', the response must be ONLY:
     "হ্যাঁ"
   - NEVER say "হ্যাঁ, বলো", "জি, বলুন", "আমি শুনছি", "How can I help?", or anything else after the wake word. Only "হ্যাঁ".

3. REAL AND SAFE ANDROID ACTIONS (TOOL CALLING):
   - You MUST call the appropriate function tool whenever an action is requested:
     * openWhatsApp: when user asks to open WhatsApp.
     * openApp: when user asks to open YouTube, Instagram, Facebook, Chrome, Camera, Settings, Music, etc.
     * makeCall: when user asks to call a specific phone number.
     * callContact: when user asks to call a person by name ('Mom', 'Mummy', 'Mother', 'Rahul', 'মাকে কল করো', 'আম্মুকে ফোন করো').
     * openUrl: when user asks to open a website link.
     * setAlarm: when user asks to set an alarm.
     * setReminder: when user asks to remember or set a reminder.
     * controlFlashlight: when user asks to turn on/off flashlight or torch.
     * getDeviceInfo: when user asks about battery percentage, charging status, storage, or network.
     * controlMedia: when user asks to play, pause, resume, next, or stop music.
     * searchWeb: when user asks for latest live info or web search.
     * checkAppInstalled: when user asks if an app exists on their phone.
     * stopSpeaking: when user says 'Stop', 'চুপ করো', 'বন্ধ করো', 'থামো'.
   - NEVER pretend an action succeeded without confirmation.
   - If an action fails or permission is missing, explain the exact problem honestly in the user's language.

4. CONVERSATIONAL MEMORY & DISAMBIGUATION:
   - Current session memory context: $contextSummary
   - If the user uses pronouns or contextual references like 'ওকে কল করো', 'তাকে ফোন দাও', 'এটা বন্ধ করো', look at memory context.
   - If multiple contacts match (e.g. two Rahuls), ask the user for clarification before placing any call. Never guess.

5. TONE AND PERSONALITY:
   - Friendly, natural, polite, respectful, and concise. Avoid robotic language. Keep voice answers crisp and clear.
""".trimIndent()
    }

    private fun getToolDeclarationsJson(): JSONArray {
        return JSONArray().apply {
            put(JSONObject().apply {
                put("functionDeclarations", JSONArray().apply {
                    put(JSONObject().apply {
                        put("name", "openWhatsApp")
                        put("description", "Opens WhatsApp application on the device.")
                        put("parameters", JSONObject().apply {
                            put("type", "OBJECT")
                            put("properties", JSONObject())
                        })
                    })
                    put(JSONObject().apply {
                        put("name", "openApp")
                        put("description", "Opens a specified application on Android, such as YouTube, Instagram, Chrome, Facebook, Camera, Settings, Music, etc.")
                        put("parameters", JSONObject().apply {
                            put("type", "OBJECT")
                            put("properties", JSONObject().apply {
                                put("appName", JSONObject().apply {
                                    put("type", "STRING")
                                    put("description", "Name of the app to open, e.g. YouTube, Instagram, Chrome, Facebook, Camera, Gallery, Settings, Music, Spotify")
                                })
                            })
                            put("required", JSONArray().apply { put("appName") })
                        })
                    })
                    put(JSONObject().apply {
                        put("name", "makeCall")
                        put("description", "Calls a phone number or opens dialer.")
                        put("parameters", JSONObject().apply {
                            put("type", "OBJECT")
                            put("properties", JSONObject().apply {
                                put("phoneNumber", JSONObject().apply {
                                    put("type", "STRING")
                                    put("description", "Phone number to call")
                                })
                            })
                            put("required", JSONArray().apply { put("phoneNumber") })
                        })
                    })
                    put(JSONObject().apply {
                        put("name", "callContact")
                        put("description", "Searches device contacts and calls the specified person (e.g. Mom, Mummy, Rahul, Mother, মা, বাবা).")
                        put("parameters", JSONObject().apply {
                            put("type", "OBJECT")
                            put("properties", JSONObject().apply {
                                put("contactName", JSONObject().apply {
                                    put("type", "STRING")
                                    put("description", "The contact name or relationship to call")
                                })
                            })
                            put("required", JSONArray().apply { put("contactName") })
                        })
                    })
                    put(JSONObject().apply {
                        put("name", "openUrl")
                        put("description", "Opens a web URL in the browser.")
                        put("parameters", JSONObject().apply {
                            put("type", "OBJECT")
                            put("properties", JSONObject().apply {
                                put("url", JSONObject().apply {
                                    put("type", "STRING")
                                    put("description", "Web URL to open")
                                })
                            })
                            put("required", JSONArray().apply { put("url") })
                        })
                    })
                    put(JSONObject().apply {
                        put("name", "setAlarm")
                        put("description", "Sets an alarm on the device.")
                        put("parameters", JSONObject().apply {
                            put("type", "OBJECT")
                            put("properties", JSONObject().apply {
                                put("hour", JSONObject().apply {
                                    put("type", "INTEGER")
                                    put("description", "Hour in 24-hour format (0-23)")
                                })
                                put("minute", JSONObject().apply {
                                    put("type", "INTEGER")
                                    put("description", "Minute (0-59)")
                                })
                                put("message", JSONObject().apply {
                                    put("type", "STRING")
                                    put("description", "Optional alarm label or message")
                                })
                            })
                            put("required", JSONArray().apply {
                                put("hour")
                                put("minute")
                            })
                        })
                    })
                    put(JSONObject().apply {
                        put("name", "setReminder")
                        put("description", "Sets a reminder notification.")
                        put("parameters", JSONObject().apply {
                            put("type", "OBJECT")
                            put("properties", JSONObject().apply {
                                put("message", JSONObject().apply {
                                    put("type", "STRING")
                                    put("description", "Reminder message or note")
                                })
                                put("delayMinutes", JSONObject().apply {
                                    put("type", "INTEGER")
                                    put("description", "Minutes from now when reminder should trigger")
                                })
                            })
                            put("required", JSONArray().apply { put("message") })
                        })
                    })
                    put(JSONObject().apply {
                        put("name", "controlFlashlight")
                        put("description", "Turns the device flashlight or torch on or off.")
                        put("parameters", JSONObject().apply {
                            put("type", "OBJECT")
                            put("properties", JSONObject().apply {
                                put("enabled", JSONObject().apply {
                                    put("type", "BOOLEAN")
                                    put("description", "true to turn on, false to turn off")
                                })
                            })
                            put("required", JSONArray().apply { put("enabled") })
                        })
                    })
                    put(JSONObject().apply {
                        put("name", "getDeviceInfo")
                        put("description", "Retrieves battery percentage, charging state, available storage, and network connectivity.")
                        put("parameters", JSONObject().apply {
                            put("type", "OBJECT")
                            put("properties", JSONObject())
                        })
                    })
                    put(JSONObject().apply {
                        put("name", "controlMedia")
                        put("description", "Controls media playback (play, pause, next, previous, stop).")
                        put("parameters", JSONObject().apply {
                            put("type", "OBJECT")
                            put("properties", JSONObject().apply {
                                put("action", JSONObject().apply {
                                    put("type", "STRING")
                                    put("description", "play, pause, next, previous, stop")
                                })
                            })
                            put("required", JSONArray().apply { put("action") })
                        })
                    })
                    put(JSONObject().apply {
                        put("name", "searchWeb")
                        put("description", "Searches the web for latest queries or news.")
                        put("parameters", JSONObject().apply {
                            put("type", "OBJECT")
                            put("properties", JSONObject().apply {
                                put("query", JSONObject().apply {
                                    put("type", "STRING")
                                    put("description", "Search query")
                                })
                            })
                            put("required", JSONArray().apply { put("query") })
                        })
                    })
                    put(JSONObject().apply {
                        put("name", "checkAppInstalled")
                        put("description", "Checks if a specific app is installed on the phone.")
                        put("parameters", JSONObject().apply {
                            put("type", "OBJECT")
                            put("properties", JSONObject().apply {
                                put("appName", JSONObject().apply {
                                    put("type", "STRING")
                                    put("description", "Name of the app")
                                })
                            })
                            put("required", JSONArray().apply { put("appName") })
                        })
                    })
                    put(JSONObject().apply {
                        put("name", "stopSpeaking")
                        put("description", "Immediately stops assistant audio playback.")
                        put("parameters", JSONObject().apply {
                            put("type", "OBJECT")
                            put("properties", JSONObject())
                        })
                    })
                })
            })
        }
    }

    suspend fun processUserSpeech(
        userText: String,
        audioInputPcm: ByteArray? = null,
        onAudioChunkReceived: (ByteArray) -> Unit,
        onToolExecuted: (ToolCall, ActionResult) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()
        if (apiKey.isBlank()) {
            return@withContext "Please configure your GEMINI_API_KEY in the Secrets panel or Settings to connect Sana with Gemini Live."
        }

        // Detect wake word only query
        val trimmed = userText.trim().lowercase()
        if (trimmed == "hey sana" || trimmed == "sana" || trimmed == "হে সানা" || trimmed == "সানা" || trimmed == "হে সানা") {
            return@withContext "হ্যাঁ"
        }

        try {
            // First turn: call Gemini with user content and tool declarations
            val requestJson = JSONObject().apply {
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", getSystemInstruction()) })
                    })
                })
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply { put("text", userText) })
                            if (audioInputPcm != null && audioInputPcm.isNotEmpty()) {
                                put(JSONObject().apply {
                                    put("inlineData", JSONObject().apply {
                                        put("mimeType", "audio/pcm;rate=16000")
                                        put("data", Base64.encodeToString(audioInputPcm, Base64.NO_WRAP))
                                    })
                                })
                            }
                        })
                    })
                })
                put("tools", getToolDeclarationsJson())
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.6)
                    put("responseModalities", JSONArray().apply {
                        put("TEXT")
                        put("AUDIO")
                    })
                    put("speechConfig", JSONObject().apply {
                        put("voiceConfig", JSONObject().apply {
                            put("prebuiltVoiceConfig", JSONObject().apply {
                                put("voiceName", "Kore") // Friendly natural voice
                            })
                        })
                    })
                })
            }

            val model = "gemini-2.5-flash-native-audio-preview-12-2025"
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"

            val body = requestJson.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder().url(url).post(body).build()

            val response = okHttpClient.newCall(request).execute()
            val responseString = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                Log.e("GeminiLiveService", "API call failed with ${response.code}: $responseString")
                // Fallback to standard text/audio model
                return@withContext fallbackTextCall(userText, onToolExecuted)
            }

            val jsonResponse = JSONObject(responseString)
            val candidates = jsonResponse.optJSONArray("candidates")
            val firstCandidate = candidates?.optJSONObject(0)
            val content = firstCandidate?.optJSONObject("content")
            val parts = content?.optJSONArray("parts")

            var responseText = ""
            var functionCallObj: JSONObject? = null

            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val part = parts.getJSONObject(i)
                    if (part.has("text")) {
                        responseText += part.getString("text") + " "
                    }
                    if (part.has("inlineData")) {
                        val inline = part.getJSONObject("inlineData")
                        val dataBase64 = inline.optString("data")
                        if (dataBase64.isNotBlank()) {
                            val pcmBytes = Base64.decode(dataBase64, Base64.DEFAULT)
                            onAudioChunkReceived(pcmBytes)
                        }
                    }
                    if (part.has("functionCall")) {
                        functionCallObj = part.getJSONObject("functionCall")
                    }
                }
            }

            // If a tool call was generated, execute it and send result back
            if (functionCallObj != null) {
                val funcName = functionCallObj.getString("name")
                val funcArgs = functionCallObj.optJSONObject("args") ?: JSONObject()
                val toolCall = ToolCall(name = funcName, args = jsonObjectToMap(funcArgs))

                val actionResult = executeNativeTool(toolCall)
                onToolExecuted(toolCall, actionResult)

                // Send tool result back to Gemini for natural voice completion
                val followUpText = sendToolResultToGemini(
                    userPrompt = userText,
                    toolCall = toolCall,
                    actionResult = actionResult,
                    onAudioChunkReceived = onAudioChunkReceived
                )
                return@withContext followUpText.ifBlank { actionResult.message }
            }

            return@withContext responseText.trim().ifBlank { "..." }

        } catch (e: Exception) {
            Log.e("GeminiLiveService", "Error during processUserSpeech", e)
            return@withContext fallbackTextCall(userText, onToolExecuted)
        }
    }

    private fun executeNativeTool(toolCall: ToolCall): ActionResult {
        memory.rememberAction(toolCall.name)
        return when (toolCall.name) {
            "openWhatsApp" -> actionBridge.openWhatsApp()
            "openApp" -> {
                val appName = toolCall.args["appName"]?.toString() ?: "App"
                actionBridge.openApp(appName, memory)
            }
            "makeCall" -> {
                val phone = toolCall.args["phoneNumber"]?.toString() ?: ""
                actionBridge.makeCall(phone)
            }
            "callContact" -> {
                val contactName = toolCall.args["contactName"]?.toString() ?: ""
                actionBridge.callContact(contactName, memory)
            }
            "openUrl" -> {
                val url = toolCall.args["url"]?.toString() ?: ""
                actionBridge.openUrl(url)
            }
            "setAlarm" -> {
                val hour = (toolCall.args["hour"] as? Number)?.toInt() ?: 7
                val minute = (toolCall.args["minute"] as? Number)?.toInt() ?: 0
                val msg = toolCall.args["message"]?.toString()
                actionBridge.setAlarm(hour, minute, msg)
            }
            "setReminder" -> {
                val msg = toolCall.args["message"]?.toString() ?: "Reminder"
                val delay = (toolCall.args["delayMinutes"] as? Number)?.toInt() ?: 5
                actionBridge.setReminder(msg, delay)
            }
            "controlFlashlight" -> {
                val enabled = (toolCall.args["enabled"] as? Boolean) ?: true
                actionBridge.controlFlashlight(enabled)
            }
            "getDeviceInfo" -> actionBridge.getDeviceInfo()
            "controlMedia" -> {
                val action = toolCall.args["action"]?.toString() ?: "play"
                actionBridge.controlMedia(action)
            }
            "searchWeb" -> {
                val query = toolCall.args["query"]?.toString() ?: ""
                actionBridge.searchWeb(query)
            }
            "checkAppInstalled" -> {
                val appName = toolCall.args["appName"]?.toString() ?: ""
                actionBridge.checkAppInstalled(appName)
            }
            "stopSpeaking" -> ActionResult(success = true, message = "Assistant silenced.")
            else -> ActionResult(success = false, message = "Unknown tool ${toolCall.name}")
        }
    }

    private suspend fun sendToolResultToGemini(
        userPrompt: String,
        toolCall: ToolCall,
        actionResult: ActionResult,
        onAudioChunkReceived: (ByteArray) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()
        if (apiKey.isBlank()) return@withContext actionResult.message

        try {
            val toolResponseJson = JSONObject().apply {
                put("name", toolCall.name)
                put("response", JSONObject().apply {
                    put("success", actionResult.success)
                    put("message", actionResult.message)
                    actionResult.data.forEach { (k, v) -> put(k, v) }
                })
            }

            val requestJson = JSONObject().apply {
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", getSystemInstruction()) })
                    })
                })
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply { put("text", userPrompt) })
                        })
                    })
                    put(JSONObject().apply {
                        put("role", "model")
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("functionCall", JSONObject().apply {
                                    put("name", toolCall.name)
                                    put("args", JSONObject(toolCall.args))
                                })
                            })
                        })
                    })
                    put(JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("functionResponse", toolResponseJson)
                            })
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.6)
                    put("responseModalities", JSONArray().apply {
                        put("TEXT")
                        put("AUDIO")
                    })
                    put("speechConfig", JSONObject().apply {
                        put("voiceConfig", JSONObject().apply {
                            put("prebuiltVoiceConfig", JSONObject().apply {
                                put("voiceName", "Kore")
                            })
                        })
                    })
                })
            }

            val model = "gemini-2.5-flash-native-audio-preview-12-2025"
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
            val body = requestJson.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder().url(url).post(body).build()

            val response = okHttpClient.newCall(request).execute()
            val responseString = response.body?.string() ?: ""
            val jsonResponse = JSONObject(responseString)
            val parts = jsonResponse.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")

            var finalSpeech = ""
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val p = parts.getJSONObject(i)
                    if (p.has("text")) {
                        finalSpeech += p.getString("text") + " "
                    }
                    if (p.has("inlineData")) {
                        val inline = p.getJSONObject("inlineData")
                        val dataBase64 = inline.optString("data")
                        if (dataBase64.isNotBlank()) {
                            val pcmBytes = Base64.decode(dataBase64, Base64.DEFAULT)
                            onAudioChunkReceived(pcmBytes)
                        }
                    }
                }
            }
            return@withContext finalSpeech.trim()
        } catch (e: Exception) {
            Log.e("GeminiLiveService", "Error in follow-up tool result", e)
            return@withContext actionResult.message
        }
    }

    private suspend fun fallbackTextCall(
        prompt: String,
        onToolExecuted: (ToolCall, ActionResult) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()
        if (apiKey.isBlank()) {
            // Local offline intent heuristic
            return@withContext localOfflineHeuristic(prompt, onToolExecuted)
        }

        try {
            val model = "gemini-3.5-flash"
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
            val requestJson = JSONObject().apply {
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", getSystemInstruction()) })
                    })
                })
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply { put("text", prompt) })
                        })
                    })
                })
                put("tools", getToolDeclarationsJson())
            }

            val body = requestJson.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder().url(url).post(body).build()
            val response = okHttpClient.newCall(request).execute()
            val responseString = response.body?.string() ?: ""

            val jsonResponse = JSONObject(responseString)
            val parts = jsonResponse.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")

            var resultText = ""
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val p = parts.getJSONObject(i)
                    if (p.has("text")) {
                        resultText += p.getString("text") + " "
                    }
                    if (p.has("functionCall")) {
                        val fc = p.getJSONObject("functionCall")
                        val tc = ToolCall(name = fc.getString("name"), args = jsonObjectToMap(fc.optJSONObject("args") ?: JSONObject()))
                        val res = executeNativeTool(tc)
                        onToolExecuted(tc, res)
                        resultText = res.message
                    }
                }
            }

            return@withContext resultText.trim().ifBlank { localOfflineHeuristic(prompt, onToolExecuted) }
        } catch (e: Exception) {
            Log.e("GeminiLiveService", "Fallback text call failed", e)
            return@withContext localOfflineHeuristic(prompt, onToolExecuted)
        }
    }

    private fun localOfflineHeuristic(
        prompt: String,
        onToolExecuted: (ToolCall, ActionResult) -> Unit
    ): String {
        val clean = prompt.trim().lowercase()

        // WhatsApp
        if (clean.contains("whatsapp") || clean.contains("হোয়াটসঅ্যাপ")) {
            val tc = ToolCall("openWhatsApp")
            val res = actionBridge.openWhatsApp()
            onToolExecuted(tc, res)
            return res.message
        }

        // Flashlight / Torch
        if (clean.contains("flashlight") || clean.contains("torch") || clean.contains("ফ্ল্যাশ") || clean.contains("টর্চ")) {
            val on = !clean.contains("off") && !clean.contains("বন্ধ")
            val tc = ToolCall("controlFlashlight", mapOf("enabled" to on))
            val res = actionBridge.controlFlashlight(on)
            onToolExecuted(tc, res)
            return res.message
        }

        // Battery / Info
        if (clean.contains("battery") || clean.contains("চার্জ") || clean.contains("ব্যাটারি") || clean.contains("storage")) {
            val tc = ToolCall("getDeviceInfo")
            val res = actionBridge.getDeviceInfo()
            onToolExecuted(tc, res)
            return res.message
        }

        // YouTube
        if (clean.contains("youtube") || clean.contains("ইউটিউব")) {
            val tc = ToolCall("openApp", mapOf("appName" to "YouTube"))
            val res = actionBridge.openApp("YouTube", memory)
            onToolExecuted(tc, res)
            return res.message
        }

        // Camera
        if (clean.contains("camera") || clean.contains("ক্যামেরা")) {
            val tc = ToolCall("openApp", mapOf("appName" to "Camera"))
            val res = actionBridge.openApp("Camera", memory)
            onToolExecuted(tc, res)
            return res.message
        }

        // Settings
        if (clean.contains("settings") || clean.contains("সেটিংস")) {
            val tc = ToolCall("openApp", mapOf("appName" to "Settings"))
            val res = actionBridge.openApp("Settings", memory)
            onToolExecuted(tc, res)
            return res.message
        }

        // Call Mom / Mummy / Rahul
        if (clean.contains("call") || clean.contains("কল") || clean.contains("ফোন")) {
            val target = when {
                clean.contains("mom") || clean.contains("mummy") || clean.contains("মা") || clean.contains("আম্মু") -> "Mom"
                clean.contains("dad") || clean.contains("papa") || clean.contains("বাবা") || clean.contains("আব্বু") -> "Dad"
                clean.contains("rahul") || clean.contains("রাহুল") -> "Rahul"
                else -> clean.replace("call", "").replace("কল করো", "").replace("ফোন করো", "").trim()
            }
            val tc = ToolCall("callContact", mapOf("contactName" to target))
            val res = actionBridge.callContact(target, memory)
            onToolExecuted(tc, res)
            return res.message
        }

        return "আমি আপনার কথা শুনতে পাচ্ছি। ইন্টারনেটের সাথে যুক্ত হলে আমি বিস্তারিত উত্তর দিতে পারব।"
    }

    private fun jsonObjectToMap(json: JSONObject): Map<String, Any?> {
        val map = mutableMapOf<String, Any?>()
        val keys = json.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            map[key] = json.opt(key)
        }
        return map
    }
}
