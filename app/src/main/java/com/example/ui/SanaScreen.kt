package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AssistantState
import com.example.data.ChatMessage
import com.example.data.MessageSender
import com.example.ui.components.ActionChip
import com.example.ui.components.SettingsDialog
import com.example.ui.components.VoiceOrb
import com.example.ui.theme.Indigo400
import com.example.ui.theme.Indigo500
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianCardBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.Pink400
import com.example.ui.theme.Purple400
import com.example.ui.theme.Purple500
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Violet500

@Composable
fun SanaScreen(
    viewModel: SanaViewModel,
    onRequestPermissions: () -> Unit
) {
    val assistantState by viewModel.assistantState.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val amplitude by viewModel.audioAmplitude.collectAsStateWithLifecycle()
    val isHandsFree by viewModel.isHandsFreeActive.collectAsStateWithLifecycle()
    val isBackground by viewModel.isBackgroundServiceActive.collectAsStateWithLifecycle()

    var showSettings by remember { mutableStateOf(false) }
    var showKeyboardInput by remember { mutableStateOf(false) }
    var typedText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val infiniteTransition = rememberInfiniteTransition(label = "pulse_dot")
    val dotPulse by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotPulse"
    )

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    if (showSettings) {
        SettingsDialog(
            isHandsFreeActive = isHandsFree,
            isBackgroundActive = isBackground,
            onToggleHandsFree = { viewModel.toggleHandsFree(it) },
            onToggleBackground = { viewModel.toggleBackgroundService(it) },
            onSaveApiKey = { viewModel.setCustomApiKey(it) },
            onRequestPermissions = onRequestPermissions,
            onDismiss = { showSettings = false }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        // Top ambient accent hairline
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Indigo500.copy(alpha = 0.6f),
                            Violet500.copy(alpha = 0.6f),
                            Color.Transparent
                        )
                    )
                )
        )

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (assistantState != AssistantState.IDLE) Color(0xFF10B981).copy(alpha = dotPulse)
                                            else Indigo400
                                        )
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when (assistantState) {
                                        AssistantState.LISTENING -> "GEMINI LIVE • LISTENING"
                                        AssistantState.PROCESSING -> "GEMINI LIVE • THINKING"
                                        AssistantState.SPEAKING -> "GEMINI LIVE • SPEAKING"
                                        AssistantState.ERROR -> "GEMINI LIVE • OFFLINE"
                                        AssistantState.IDLE -> if (isHandsFree) "GEMINI LIVE • ACTIVE" else "GEMINI LIVE • STANDBY"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (assistantState != AssistantState.IDLE) Indigo400 else Slate500,
                                    letterSpacing = 1.6.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Sana",
                                style = MaterialTheme.typography.headlineLarge,
                                color = Slate100,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.5).sp
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (assistantState == AssistantState.SPEAKING) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF3F1522))
                                        .border(1.dp, RoseAccent.copy(alpha = 0.5f), CircleShape)
                                        .clickable { viewModel.interruptAndSilence() }
                                        .testTag("silence_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Stop,
                                        contentDescription = "Silence",
                                        tint = RoseAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(Slate800.copy(alpha = 0.8f))
                                    .border(1.dp, Slate700.copy(alpha = 0.5f), CircleShape)
                                    .clickable { viewModel.clearHistory() }
                                    .testTag("clear_history_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.ClearAll,
                                    contentDescription = "Clear History",
                                    tint = Slate300,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(Slate800.copy(alpha = 0.8f))
                                    .border(1.dp, Slate700.copy(alpha = 0.5f), CircleShape)
                                    .clickable { showSettings = true }
                                    .testTag("settings_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Settings,
                                    contentDescription = "Settings",
                                    tint = Slate300,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Hero Voice Orb & Acoustic Centerpiece
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Radial ambient purple background aura
                    Box(
                        modifier = Modifier
                            .size(240.dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Violet500.copy(alpha = 0.12f),
                                        Indigo500.copy(alpha = 0.05f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        VoiceOrb(
                            state = assistantState,
                            amplitude = amplitude,
                            orbSize = 160.dp,
                            onClick = {
                                if (assistantState == AssistantState.LISTENING) {
                                    viewModel.stopListeningAndSend()
                                } else {
                                    viewModel.startListening()
                                }
                            },
                            modifier = Modifier.testTag("voice_orb_interactive")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Status preview / quote
                        Text(
                            text = when (assistantState) {
                                AssistantState.LISTENING -> "শুনছি..."
                                AssistantState.SPEAKING -> "হ্যাঁ"
                                AssistantState.PROCESSING -> "ভাবছি..."
                                AssistantState.ERROR -> "পুনরায় চেষ্টা করুন"
                                AssistantState.IDLE -> if (isHandsFree) "হ্যাঁ" else "সানা"
                            },
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Light,
                            color = Color.White
                        )

                        Text(
                            text = when (assistantState) {
                                AssistantState.LISTENING -> "\"বলুন কি সাহায্য করতে পারি?\""
                                AssistantState.SPEAKING -> "\"শুনছি, বলুন...\""
                                AssistantState.PROCESSING -> "\"এক সেকেন্ড...\""
                                AssistantState.ERROR -> "\"কথা বলুন বা ট্যাপ করুন\""
                                AssistantState.IDLE -> "\"WhatsApp খুলে দাও\""
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Medium,
                            color = Slate400
                        )
                    }
                }

                // Quick Action Suggestion Chips
                val quickCommands = listOf(
                    "WhatsApp খুলে দাও",
                    "YouTube kholo",
                    "Flashlight on করো",
                    "Battery কত?",
                    "Call Mom",
                    "Set alarm 7 AM",
                    "Open Camera",
                    "Play Music"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickCommands.forEach { cmd ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFF14141E))
                                .border(1.dp, Slate800, RoundedCornerShape(20.dp))
                                .clickable { viewModel.processDirectCommand(cmd) }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = cmd,
                                style = MaterialTheme.typography.labelMedium,
                                color = Slate300
                            )
                        }
                    }
                }

                // Live Conversation / Activity Feed
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages, key = { it.id }) { message ->
                        ChatMessageItem(message = message)
                    }
                }

                // Bottom Floating Control Dock (Elegant Dark pill dock)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    // Optional keyboard input expanded drawer
                    AnimatedVisibility(
                        visible = showKeyboardInput,
                        enter = fadeIn() + slideInVertically { it },
                        exit = fadeOut() + slideOutVertically { it }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = typedText,
                                onValueChange = { typedText = it },
                                placeholder = { Text("Type prompt or action...", color = Slate500) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("command_input_field"),
                                singleLine = true,
                                shape = RoundedCornerShape(20.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = ObsidianSurface,
                                    unfocusedContainerColor = ObsidianSurface,
                                    focusedBorderColor = Indigo400,
                                    unfocusedBorderColor = Slate800,
                                    focusedTextColor = Slate100,
                                    unfocusedTextColor = Slate200
                                ),
                                trailingIcon = {
                                    if (typedText.isNotBlank()) {
                                        IconButton(
                                            onClick = {
                                                viewModel.processDirectCommand(typedText)
                                                typedText = ""
                                            },
                                            modifier = Modifier.testTag("send_command_button")
                                        ) {
                                            Icon(Icons.Default.Send, contentDescription = "Send", tint = Indigo400)
                                        }
                                    }
                                }
                            )
                        }
                    }

                    // Frosted Pill Dock
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(32.dp))
                            .background(Color(0xFF14141E).copy(alpha = 0.92f))
                            .border(1.dp, Color(0xFF26263A), RoundedCornerShape(32.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Left: Keyboard / Mute Toggle Button
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(if (showKeyboardInput) Indigo500.copy(alpha = 0.2f) else Slate800)
                                    .border(
                                        1.dp,
                                        if (showKeyboardInput) Indigo400 else Slate700,
                                        CircleShape
                                    )
                                    .clickable {
                                        if (assistantState == AssistantState.SPEAKING) {
                                            viewModel.interruptAndSilence()
                                        } else {
                                            showKeyboardInput = !showKeyboardInput
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (assistantState == AssistantState.SPEAKING) Icons.Default.VolumeOff
                                    else if (showKeyboardInput) Icons.Default.Keyboard
                                    else Icons.Default.Keyboard,
                                    contentDescription = "Toggle Keyboard / Mute",
                                    tint = if (assistantState == AssistantState.SPEAKING) RoseAccent else Slate200,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // Center: High-contrast primary action pill
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 12.dp)
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(25.dp))
                                    .background(
                                        if (assistantState == AssistantState.LISTENING) Color(0xFFFFFFFF)
                                        else if (assistantState == AssistantState.SPEAKING) Color(0xFF241624)
                                        else Color(0xFFFFFFFF)
                                    )
                                    .border(
                                        1.dp,
                                        if (assistantState == AssistantState.SPEAKING) Purple400 else Color.Transparent,
                                        RoundedCornerShape(25.dp)
                                    )
                                    .clickable {
                                        if (assistantState == AssistantState.LISTENING) {
                                            viewModel.stopListeningAndSend()
                                        } else if (assistantState == AssistantState.SPEAKING) {
                                            viewModel.interruptAndSilence()
                                        } else {
                                            viewModel.startListening()
                                        }
                                    }
                                    .testTag("main_mic_fab"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (assistantState == AssistantState.LISTENING) RoseAccent
                                                else if (assistantState == AssistantState.SPEAKING) Purple400
                                                else Color(0xFF10B981)
                                            )
                                    )
                                    Text(
                                        text = when (assistantState) {
                                            AssistantState.LISTENING -> "STOP LISTENING"
                                            AssistantState.SPEAKING -> "SILENCE SANA"
                                            AssistantState.PROCESSING -> "PROCESSING..."
                                            else -> "START VOICE"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        color = if (assistantState == AssistantState.SPEAKING) Slate100 else ObsidianBlack
                                    )
                                }
                            }

                            // Right: Settings Shortcut Button
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(Slate800)
                                    .border(1.dp, Slate700, CircleShape)
                                    .clickable { showSettings = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Settings",
                                    tint = Slate200,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Mode Indicators (Keyboard • Voice • Memory)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Keyboard mode indicator
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable { showKeyboardInput = !showKeyboardInput }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(if (showKeyboardInput) Indigo400 else Slate600)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "KEYBOARD",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    fontWeight = if (showKeyboardInput) FontWeight.Bold else FontWeight.Normal,
                                    color = if (showKeyboardInput) Indigo400 else Slate500,
                                    letterSpacing = 1.sp
                                )
                            }

                            // Voice mode indicator (Active)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable { viewModel.startListening() }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(Indigo400)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "VOICE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Indigo400,
                                    letterSpacing = 1.sp
                                )
                            }

                            // Memory / Context indicator
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable { showSettings = true }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(Slate600)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "MEMORY",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Slate500,
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatMessageItem(message: ChatMessage) {
    when (message.sender) {
        MessageSender.USER -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF262146)
                    ),
                    shape = RoundedCornerShape(18.dp, 18.dp, 3.dp, 18.dp),
                    border = BorderStroke(1.dp, Color(0xFF383262)),
                    modifier = Modifier.fillMaxWidth(0.84f)
                ) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate100,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        }

        MessageSender.SANA -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Indigo500, Violet500)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF161622)
                    ),
                    shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 3.dp),
                    border = BorderStroke(1.dp, Color(0xFF27273C)),
                    modifier = Modifier.fillMaxWidth(0.86f)
                ) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate200,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        }

        MessageSender.SYSTEM -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                if (message.toolCall != null) {
                    ActionChip(
                        toolCall = message.toolCall,
                        resultMessage = message.toolResult ?: message.text
                    )
                } else {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate500,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

