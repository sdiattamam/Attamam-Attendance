package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AppFontPreset

val OutfitFontFamily = FontFamily(
  Font(R.font.outfit, FontWeight.Normal),
  Font(R.font.outfit, FontWeight.Medium),
  Font(R.font.outfit, FontWeight.SemiBold),
  Font(R.font.outfit, FontWeight.Bold),
)

val PlusJakartaSansFontFamily = FontFamily(
  Font(R.font.plus_jakarta_sans, FontWeight.Normal),
  Font(R.font.plus_jakarta_sans, FontWeight.Medium),
  Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
  Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

val PoppinsFontFamily = FontFamily(
  Font(R.font.poppins, FontWeight.Normal),
  Font(R.font.poppins, FontWeight.Medium),
  Font(R.font.poppins, FontWeight.SemiBold),
  Font(R.font.poppins, FontWeight.Bold),
)

val LoraFontFamily = FontFamily(
  Font(R.font.lora, FontWeight.Normal),
  Font(R.font.lora, FontWeight.Medium),
  Font(R.font.lora, FontWeight.SemiBold),
  Font(R.font.lora, FontWeight.Bold),
)

val JetBrainsMonoFontFamily = FontFamily(
  Font(R.font.jetbrains_mono, FontWeight.Normal),
  Font(R.font.jetbrains_mono, FontWeight.Medium),
  Font(R.font.jetbrains_mono, FontWeight.SemiBold),
  Font(R.font.jetbrains_mono, FontWeight.Bold),
)

fun AppFontPreset.fontFamilies(): Pair<FontFamily, FontFamily> = when (this) {
  AppFontPreset.OUTFIT_JAKARTA -> OutfitFontFamily to PlusJakartaSansFontFamily
  AppFontPreset.POPPINS -> PoppinsFontFamily to PoppinsFontFamily
  AppFontPreset.PLUS_JAKARTA -> PlusJakartaSansFontFamily to PlusJakartaSansFontFamily
  AppFontPreset.LORA_SERIF -> LoraFontFamily to LoraFontFamily
  AppFontPreset.JETBRAINS_MONO -> JetBrainsMonoFontFamily to JetBrainsMonoFontFamily
}

fun buildAppTypography(
  fontPreset: AppFontPreset = AppFontPreset.OUTFIT_JAKARTA,
  scaleMultiplier: Float = 1.0f,
): Typography {
  val (displayFont, bodyFont) = fontPreset.fontFamilies()
  val s = scaleMultiplier.coerceIn(0.85f, 1.2f)
  return Typography(
    displayLarge = TextStyle(
      fontFamily = displayFont,
      fontWeight = FontWeight.Bold,
      fontSize = (36f * s).sp,
      lineHeight = (42f * s).sp,
      letterSpacing = (-0.5).sp,
    ),
    displayMedium = TextStyle(
      fontFamily = displayFont,
      fontWeight = FontWeight.Bold,
      fontSize = (30f * s).sp,
      lineHeight = (36f * s).sp,
      letterSpacing = (-0.25).sp,
    ),
    headlineLarge = TextStyle(
      fontFamily = displayFont,
      fontWeight = FontWeight.SemiBold,
      fontSize = (26f * s).sp,
      lineHeight = (32f * s).sp,
    ),
    headlineMedium = TextStyle(
      fontFamily = displayFont,
      fontWeight = FontWeight.SemiBold,
      fontSize = (22f * s).sp,
      lineHeight = (28f * s).sp,
    ),
    titleLarge = TextStyle(
      fontFamily = bodyFont,
      fontWeight = FontWeight.SemiBold,
      fontSize = (19f * s).sp,
      lineHeight = (26f * s).sp,
    ),
    titleMedium = TextStyle(
      fontFamily = bodyFont,
      fontWeight = FontWeight.SemiBold,
      fontSize = (16f * s).sp,
      lineHeight = (22f * s).sp,
      letterSpacing = 0.1.sp,
    ),
    titleSmall = TextStyle(
      fontFamily = bodyFont,
      fontWeight = FontWeight.Medium,
      fontSize = (14f * s).sp,
      lineHeight = (20f * s).sp,
      letterSpacing = 0.1.sp,
    ),
    bodyLarge = TextStyle(
      fontFamily = bodyFont,
      fontWeight = FontWeight.Normal,
      fontSize = (15f * s).sp,
      lineHeight = (22f * s).sp,
    ),
    bodyMedium = TextStyle(
      fontFamily = bodyFont,
      fontWeight = FontWeight.Normal,
      fontSize = (13.5f * s).sp,
      lineHeight = (19f * s).sp,
    ),
    bodySmall = TextStyle(
      fontFamily = bodyFont,
      fontWeight = FontWeight.Normal,
      fontSize = (12f * s).sp,
      lineHeight = (16f * s).sp,
    ),
    labelLarge = TextStyle(
      fontFamily = bodyFont,
      fontWeight = FontWeight.SemiBold,
      fontSize = (14f * s).sp,
      lineHeight = (20f * s).sp,
      letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
      fontFamily = bodyFont,
      fontWeight = FontWeight.Medium,
      fontSize = (12f * s).sp,
      lineHeight = (16f * s).sp,
      letterSpacing = 0.25.sp,
    ),
    labelSmall = TextStyle(
      fontFamily = bodyFont,
      fontWeight = FontWeight.Medium,
      fontSize = (11f * s).sp,
      lineHeight = (14f * s).sp,
      letterSpacing = 0.3.sp,
    ),
  )
}

val AppTypography = buildAppTypography()
