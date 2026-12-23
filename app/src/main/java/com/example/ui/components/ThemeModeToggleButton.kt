package com.example.ui.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import com.example.data.local.AppThemeMode
import com.example.ui.theme.LocalAppAppearance

@Composable
fun ThemeModeToggleButton(
  onSetThemeMode: (AppThemeMode) -> Unit,
  modifier: Modifier = Modifier,
  tint: Color = MaterialTheme.colorScheme.onBackground,
  testTag: String = "theme_mode_toggle_button",
) {
  val appearance = LocalAppAppearance.current
  val isSystemDark = isSystemInDarkTheme()
  val isCurrentlyDark = when (appearance.themeMode) {
    AppThemeMode.DARK -> true
    AppThemeMode.LIGHT -> false
    AppThemeMode.SYSTEM -> isSystemDark
  }

  IconButton(
    onClick = {
      val nextMode = if (isCurrentlyDark) AppThemeMode.LIGHT else AppThemeMode.DARK
      onSetThemeMode(nextMode)
    },
    modifier = modifier.testTag(testTag),
  ) {
    Icon(
      imageVector = if (isCurrentlyDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
      contentDescription = if (isCurrentlyDark) "Ganti ke mode terang" else "Ganti ke mode gelap",
      tint = tint,
    )
  }
}
