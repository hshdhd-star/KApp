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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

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

@Composable
fun FolioTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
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
