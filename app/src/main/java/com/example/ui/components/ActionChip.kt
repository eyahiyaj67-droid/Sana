package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.ToolCall
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate800

@Composable
fun ActionChip(
    toolCall: ToolCall?,
    resultMessage: String?,
    modifier: Modifier = Modifier
) {
    val (icon, label, color) = when (toolCall?.name) {
        "openWhatsApp" -> Triple(Icons.Default.Apps, "WhatsApp", Color(0xFF25D366))
        "openApp" -> Triple(Icons.Default.Apps, "App: ${toolCall.args["appName"] ?: "Launch"}", Color(0xFFC084FC))
        "makeCall", "callContact" -> Triple(Icons.Default.Call, "Phone: ${toolCall.args["contactName"] ?: toolCall.args["phoneNumber"] ?: "Call"}", Color(0xFF34D399))
        "controlFlashlight" -> Triple(Icons.Default.FlashlightOn, "Flashlight", Color(0xFFFBBF24))
        "getDeviceInfo" -> Triple(Icons.Default.BatteryChargingFull, "Device State", Color(0xFF38BDF8))
        "setAlarm", "setReminder" -> Triple(Icons.Default.Timer, "Alarm/Reminder", Color(0xFFFB923C))
        "controlMedia" -> Triple(Icons.Default.MusicNote, "Media Control", Color(0xFFF472B6))
        "searchWeb" -> Triple(Icons.Default.Search, "Web Search", Color(0xFF818CF8))
        else -> Triple(Icons.Default.CheckCircle, "Action Done", Color(0xFF34D399))
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF161622))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = resultMessage ?: label,
            style = MaterialTheme.typography.labelSmall,
            color = Slate200
        )
    }
}

