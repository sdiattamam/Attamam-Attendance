package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.local.AppAppearanceConfig
import com.example.data.local.AppColorPreset
import com.example.data.local.AppThemeMode

val LocalAppAppearance = staticCompositionLocalOf { AppAppearanceConfig() }

fun buildColorScheme(
  preset: AppColorPreset,
  darkTheme: Boolean,
): ColorScheme {
  val tokens = preset.toPaletteTokens()
  return if (darkTheme) {
    darkColorScheme(
      primary = tokens.darkPrimary,
      onPrimary = tokens.darkOnPrimary,
      primaryContainer = tokens.darkPrimaryContainer,
      onPrimaryContainer = tokens.darkOnPrimaryContainer,
      secondary = tokens.darkSecondary,
      onSecondary = tokens.darkOnSecondary,
      secondaryContainer = tokens.darkSecondaryContainer,
      onSecondaryContainer = tokens.darkOnSecondaryContainer,
      tertiary = TealDarkTertiary,
      onTertiary = TealDarkOnTertiary,
      tertiaryContainer = TealDarkTertiaryContainer,
      onTertiaryContainer = TealDarkOnTertiaryContainer,
      background = tokens.darkBackground,
      onBackground = DarkOnBackground,
      surface = tokens.darkSurface,
      onSurface = DarkOnSurface,
      surfaceVariant = tokens.darkSurfaceVariant,
      onSurfaceVariant = DarkOnSurfaceVariant,
      outline = DarkOutline,
      outlineVariant = DarkOutlineVariant,
      error = StatusErrorContainer,
      errorContainer = StatusError,
    )
  } else {
    lightColorScheme(
      primary = tokens.lightPrimary,
      onPrimary = Color.White,
      primaryContainer = tokens.lightPrimaryContainer,
      onPrimaryContainer = tokens.lightOnPrimaryContainer,
      secondary = tokens.lightSecondary,
      onSecondary = Color.White,
      secondaryContainer = tokens.lightSecondaryContainer,
      onSecondaryContainer = tokens.lightOnSecondaryContainer,
      tertiary = TealTertiary,
      onTertiary = TealOnTertiary,
      tertiaryContainer = TealTertiaryContainer,
      onTertiaryContainer = TealOnTertiaryContainer,
      background = tokens.lightBackground,
      onBackground = LightOnBackground,
      surface = LightSurface,
      onSurface = LightOnSurface,
      surfaceVariant = tokens.lightSurfaceVariant,
      onSurfaceVariant = LightOnSurfaceVariant,
      outline = LightOutline,
      outlineVariant = LightOutlineVariant,
      error = StatusError,
      errorContainer = StatusErrorContainer,
    )
  }
}

val AppShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AttamamTheme(
  appearance: AppAppearanceConfig = AppAppearanceConfig(),
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val darkTheme = when (appearance.themeMode) {
    AppThemeMode.SYSTEM -> systemDark
    AppThemeMode.LIGHT -> false
    AppThemeMode.DARK -> true
  }
  val colorScheme = remember(appearance.colorPreset, darkTheme) {
    buildColorScheme(appearance.colorPreset, darkTheme)
  }
  val typography = remember(appearance.fontPreset, appearance.fontScale) {
    buildAppTypography(appearance.fontPreset, appearance.fontScale.multiplier)
  }

  CompositionLocalProvider(LocalAppAppearance provides appearance) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = typography,
      shapes = AppShapes,
      content = content,
    )
  }
}

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  AttamamTheme(
    appearance = AppAppearanceConfig(
      themeMode = if (darkTheme) AppThemeMode.DARK else AppThemeMode.LIGHT
    ),
    content = content,
  )
}
