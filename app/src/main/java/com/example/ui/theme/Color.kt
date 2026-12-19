package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Modern minimalist editorial gallery palette — calm monochrome accents so photos take center stage
val InkPrimary = Color(0xFF181B22)
val InkPrimaryDark = Color(0xFFECEEF3)
val InkContainer = Color(0xFFE9EBEF)
val InkContainerDark = Color(0xFF262A33)

val SlateSecondary = Color(0xFF525866)
val SlateSecondaryDark = Color(0xFFB3BAC8)
val SlateContainer = Color(0xFFF0F1F4)
val SlateContainerDark = Color(0xFF1E222A)

val SageTertiary = Color(0xFF2E6F5E)
val SageTertiaryDark = Color(0xFF7BC4B0)
val SageContainer = Color(0xFFE3F0EC)
val SageContainerDark = Color(0xFF15312A)

// Light neutral surfaces — crisp soft-stone gallery canvas
val LightBackground = Color(0xFFF7F7F8)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEEEEF0)
val LightSurfaceContainerLow = Color(0xFFF2F3F5)
val LightSurfaceContainerHigh = Color(0xFFE7E8EC)
val LightOnSurface = Color(0xFF14161B)
val LightOnSurfaceVariant = Color(0xFF636976)
val LightOutline = Color(0xFFCFD3DC)
val LightOutlineVariant = Color(0xFFE6E8EC)

// Dark neutral surfaces — obsidian gallery theater
val DarkBackground = Color(0xFF0C0D10)
val DarkSurface = Color(0xFF15171B)
val DarkSurfaceVariant = Color(0xFF21242B)
val DarkSurfaceContainerLow = Color(0xFF111317)
val DarkSurfaceContainerHigh = Color(0xFF262A33)
val DarkOnSurface = Color(0xFFF2F4F8)
val DarkOnSurfaceVariant = Color(0xFF98A0AE)
val DarkOutline = Color(0xFF393F4D)
val DarkOutlineVariant = Color(0xFF232730)

val AccentPaletteOptions: List<String> = listOf(
  "#181B22", // Ink
  "#475569", // Slate
  "#2E6F5E", // Sage
  "#3B5998", // Denim
  "#A84A3A", // Terracotta
  "#6B5B95", // Iris
  "#B07A3B", // Sand
  "#9B4666", // Rose
)

fun parseAccentColor(hex: String, fallback: Color = InkPrimary): Color =
  try {
    Color(android.graphics.Color.parseColor(hex))
  } catch (_: Exception) {
    fallback
  }
