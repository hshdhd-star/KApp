package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode(val label: String) {
  SYSTEM("System"),
  LIGHT("Day"),
  DARK("Night"),
}

private val DarkColorScheme = darkColorScheme(
  primary = InkPrimaryDark,
  onPrimary = Color(0xFF111317),
  primaryContainer = InkContainerDark,
  onPrimaryContainer = Color(0xFFECEEF3),
  secondary = SlateSecondaryDark,
  onSecondary = Color(0xFF14171D),
  secondaryContainer = SlateContainerDark,
  onSecondaryContainer = Color(0xFFDCE0E8),
  tertiary = SageTertiaryDark,
  onTertiary = Color(0xFF07231C),
  tertiaryContainer = SageContainerDark,
  onTertiaryContainer = Color(0xFFCDE9E0),
  background = DarkBackground,
  onBackground = DarkOnSurface,
  surface = DarkSurface,
  onSurface = DarkOnSurface,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkOnSurfaceVariant,
  surfaceContainerLowest = Color(0xFF090A0D),
  surfaceContainerLow = DarkSurfaceContainerLow,
  surfaceContainer = DarkSurface,
  surfaceContainerHigh = DarkSurfaceContainerHigh,
  surfaceContainerHighest = Color(0xFF303540),
  outline = DarkOutline,
  outlineVariant = DarkOutlineVariant,
)

private val LightColorScheme = lightColorScheme(
  primary = InkPrimary,
  onPrimary = Color.White,
  primaryContainer = InkContainer,
  onPrimaryContainer = Color(0xFF14161B),
  secondary = SlateSecondary,
  onSecondary = Color.White,
  secondaryContainer = SlateContainer,
  onSecondaryContainer = Color(0xFF1D2028),
  tertiary = SageTertiary,
  onTertiary = Color.White,
  tertiaryContainer = SageContainer,
  onTertiaryContainer = Color(0xFF10342A),
  background = LightBackground,
  onBackground = LightOnSurface,
  surface = LightSurface,
  onSurface = LightOnSurface,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightOnSurfaceVariant,
  surfaceContainerLowest = Color.White,
  surfaceContainerLow = LightSurfaceContainerLow,
  surfaceContainer = LightSurface,
  surfaceContainerHigh = LightSurfaceContainerHigh,
  surfaceContainerHighest = Color(0xFFDDDFE5),
  outline = LightOutline,
  outlineVariant = LightOutlineVariant,
)

val FolioShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

private fun parseValidHexColorOrNull(hex: String?): Color? {
  val clean = hex?.trim().orEmpty()
  if (clean.isEmpty()) return null
  val normalized = if (clean.startsWith("#")) clean else "#$clean"
  if (!Regex("^#[0-9A-Fa-f]{6}$").matches(normalized)) return null
  return try {
    Color(android.graphics.Color.parseColor(normalized))
  } catch (_: Exception) {
    null
  }
}

private fun contrastingOnColor(bg: Color): Color {
  return if (bg.luminance() > 0.45f) Color(0xFF121418) else Color.White
}

private fun blendColors(base: Color, overlay: Color, fraction: Float): Color {
  val inv = 1f - fraction
  return Color(
    red = base.red * inv + overlay.red * fraction,
    green = base.green * inv + overlay.green * fraction,
    blue = base.blue * inv + overlay.blue * fraction,
    alpha = 1f,
  )
}

@Composable
fun FolioTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  customAccentHex: String? = null,
  content: @Composable () -> Unit,
) {
  val darkTheme = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }

  val baseScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val customAccent = parseValidHexColorOrNull(customAccentHex)
  val colorScheme = if (customAccent != null) {
    val primaryColor = if (darkTheme && customAccent.luminance() < 0.08f) {
      blendColors(customAccent, Color.White, 0.52f)
    } else if (!darkTheme && customAccent.luminance() > 0.92f) {
      blendColors(customAccent, Color.Black, 0.25f)
    } else {
      customAccent
    }
    val containerColor = if (darkTheme) {
      blendColors(DarkSurface, primaryColor, 0.26f)
    } else {
      blendColors(Color.White, primaryColor, 0.14f)
    }
    val onContainerColor = if (darkTheme) {
      blendColors(primaryColor, Color.White, 0.78f)
    } else {
      blendColors(primaryColor, Color.Black, 0.62f)
    }
    baseScheme.copy(
      primary = primaryColor,
      onPrimary = contrastingOnColor(primaryColor),
      primaryContainer = containerColor,
      onPrimaryContainer = onContainerColor,
      secondary = primaryColor.copy(alpha = 0.85f),
      onSecondary = contrastingOnColor(primaryColor),
    )
  } else {
    baseScheme
  }

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
      }
    }
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = FolioShapes,
    content = content,
  )
}
