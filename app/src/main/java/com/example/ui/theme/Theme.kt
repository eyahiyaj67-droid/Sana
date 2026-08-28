package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val ElegantDarkColorScheme =
  darkColorScheme(
    primary = Indigo400,
    onPrimary = ObsidianBlack,
    primaryContainer = Color(0xFF2E2756),
    onPrimaryContainer = Slate100,
    secondary = Purple400,
    onSecondary = ObsidianBlack,
    secondaryContainer = Color(0xFF38234D),
    onSecondaryContainer = Slate100,
    tertiary = Pink400,
    onTertiary = ObsidianBlack,
    tertiaryContainer = Color(0xFF4A1A2E),
    onTertiaryContainer = Slate100,
    background = ObsidianBlack,
    onBackground = Slate100,
    surface = ObsidianSurface,
    onSurface = Slate50,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = Slate400,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = Color(0xFF2B2B3D),
    outline = Slate700,
    outlineVariant = Slate800,
    error = RoseAccent,
    onError = Color.White
  )

private val ElegantLightColorScheme =
  lightColorScheme(
    primary = Indigo600,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = Purple600,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3E8FF),
    onSecondaryContainer = Color(0xFF3B0764),
    tertiary = Pink500,
    onTertiary = Color.White,
    background = Color(0xFFFAFAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0)
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true,
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> ElegantDarkColorScheme
      else -> ElegantLightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}

