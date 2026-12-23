package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.data.local.AppColorPreset

// Brand Palette: SD Islam At-Tamam (Emerald & Warm Gold)
val EmeraldPrimary = Color(0xFF0D5C43)
val EmeraldOnPrimary = Color(0xFFFFFFFF)
val EmeraldPrimaryContainer = Color(0xFFBDF2DA)
val EmeraldOnPrimaryContainer = Color(0xFF002116)

val GoldSecondary = Color(0xFFC2871A)
val GoldOnSecondary = Color(0xFFFFFFFF)
val GoldSecondaryContainer = Color(0xFFFFE6B3)
val GoldOnSecondaryContainer = Color(0xFF281900)

val TealTertiary = Color(0xFF1E6E78)
val TealOnTertiary = Color(0xFFFFFFFF)
val TealTertiaryContainer = Color(0xFFC7EDF2)
val TealOnTertiaryContainer = Color(0xFF002024)

val LightBackground = Color(0xFFF5F8F6)
val LightOnBackground = Color(0xFF161D1A)
val LightSurface = Color(0xFFFAFDFB)
val LightOnSurface = Color(0xFF161D1A)
val LightSurfaceVariant = Color(0xFFDFE8E3)
val LightOnSurfaceVariant = Color(0xFF3F4944)
val LightOutline = Color(0xFF6F7A74)
val LightOutlineVariant = Color(0xFFBEC9C3)

// Dark Theme Palette
val EmeraldDarkPrimary = Color(0xFF7FD9B4)
val EmeraldDarkOnPrimary = Color(0xFF003828)
val EmeraldDarkPrimaryContainer = Color(0xFF00513B)
val EmeraldDarkOnPrimaryContainer = Color(0xFFBDF2DA)

val GoldDarkSecondary = Color(0xFFF3C35F)
val GoldDarkOnSecondary = Color(0xFF422C00)
val GoldDarkSecondaryContainer = Color(0xFF5E4100)
val GoldDarkOnSecondaryContainer = Color(0xFFFFE6B3)

val TealDarkTertiary = Color(0xFF8FD0D9)
val TealDarkOnTertiary = Color(0xFF00363C)
val TealDarkTertiaryContainer = Color(0xFF004F57)
val TealDarkOnTertiaryContainer = Color(0xFFC7EDF2)

val DarkBackground = Color(0xFF0E1512)
val DarkOnBackground = Color(0xFFDEE4E0)
val DarkSurface = Color(0xFF121A17)
val DarkOnSurface = Color(0xFFDEE4E0)
val DarkSurfaceVariant = Color(0xFF222D28)
val DarkOnSurfaceVariant = Color(0xFFBEC9C3)
val DarkOutline = Color(0xFF88938D)
val DarkOutlineVariant = Color(0xFF3F4944)

// Semantic Status Colors
val StatusSuccess = Color(0xFF1A7F54)
val StatusSuccessContainer = Color(0xFFD5F5E6)
val StatusWarning = Color(0xFFB56E08)
val StatusWarningContainer = Color(0xFFFFECC9)
val StatusInfo = Color(0xFF1E6E9E)
val StatusInfoContainer = Color(0xFFD6ECFA)
val StatusError = Color(0xFFBA1A1A)
val StatusErrorContainer = Color(0xFFFFDAD6)

// Leaderboard Medal Colors
val MedalGold = Color(0xFFD49B1A)
val MedalGoldContainer = Color(0xFFFFF0C2)
val MedalSilver = Color(0xFF6B7785)
val MedalSilverContainer = Color(0xFFE6ECF2)
val MedalBronze = Color(0xFFA96533)
val MedalBronzeContainer = Color(0xFFF6DFCE)

data class AccentPaletteTokens(
  val lightPrimary: Color,
  val lightPrimaryContainer: Color,
  val lightOnPrimaryContainer: Color,
  val lightSecondary: Color,
  val lightSecondaryContainer: Color,
  val lightOnSecondaryContainer: Color,
  val darkPrimary: Color,
  val darkOnPrimary: Color,
  val darkPrimaryContainer: Color,
  val darkOnPrimaryContainer: Color,
  val darkSecondary: Color,
  val darkOnSecondary: Color,
  val darkSecondaryContainer: Color,
  val darkOnSecondaryContainer: Color,
  val lightBackground: Color,
  val lightSurfaceVariant: Color,
  val darkBackground: Color,
  val darkSurface: Color,
  val darkSurfaceVariant: Color,
)

fun AppColorPreset.toPaletteTokens(): AccentPaletteTokens {
  if (this == AppColorPreset.EMERALD) {
    return AccentPaletteTokens(
      lightPrimary = EmeraldPrimary,
      lightPrimaryContainer = EmeraldPrimaryContainer,
      lightOnPrimaryContainer = EmeraldOnPrimaryContainer,
      lightSecondary = GoldSecondary,
      lightSecondaryContainer = GoldSecondaryContainer,
      lightOnSecondaryContainer = GoldOnSecondaryContainer,
      darkPrimary = EmeraldDarkPrimary,
      darkOnPrimary = EmeraldDarkOnPrimary,
      darkPrimaryContainer = EmeraldDarkPrimaryContainer,
      darkOnPrimaryContainer = EmeraldDarkOnPrimaryContainer,
      darkSecondary = GoldDarkSecondary,
      darkOnSecondary = GoldDarkOnSecondary,
      darkSecondaryContainer = GoldDarkSecondaryContainer,
      darkOnSecondaryContainer = GoldDarkOnSecondaryContainer,
      lightBackground = LightBackground,
      lightSurfaceVariant = LightSurfaceVariant,
      darkBackground = DarkBackground,
      darkSurface = DarkSurface,
      darkSurfaceVariant = DarkSurfaceVariant,
    )
  }

  val base = Color(swatchHex)
  val accent = Color(accentHex)
  return AccentPaletteTokens(
    lightPrimary = base,
    lightPrimaryContainer = lerp(base, Color.White, 0.80f),
    lightOnPrimaryContainer = lerp(base, Color.Black, 0.55f),
    lightSecondary = accent,
    lightSecondaryContainer = lerp(accent, Color.White, 0.78f),
    lightOnSecondaryContainer = lerp(accent, Color.Black, 0.55f),
    darkPrimary = lerp(base, Color.White, 0.56f),
    darkOnPrimary = lerp(base, Color.Black, 0.65f),
    darkPrimaryContainer = lerp(base, Color.Black, 0.25f),
    darkOnPrimaryContainer = lerp(base, Color.White, 0.82f),
    darkSecondary = lerp(accent, Color.White, 0.58f),
    darkOnSecondary = lerp(accent, Color.Black, 0.62f),
    darkSecondaryContainer = lerp(accent, Color.Black, 0.30f),
    darkOnSecondaryContainer = lerp(accent, Color.White, 0.82f),
    lightBackground = lerp(base, Color(0xFFF9FAFB), 0.96f),
    lightSurfaceVariant = lerp(base, Color(0xFFEAEEF0), 0.88f),
    darkBackground = lerp(base, Color(0xFF0E1012), 0.92f),
    darkSurface = lerp(base, Color(0xFF14181B), 0.90f),
    darkSurfaceVariant = lerp(base, Color(0xFF23292D), 0.84f),
  )
}
