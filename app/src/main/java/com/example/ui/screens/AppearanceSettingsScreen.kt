package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppAppearanceConfig
import com.example.data.local.AppColorPreset
import com.example.data.local.AppFontPreset
import com.example.data.local.AppFontScale
import com.example.data.local.AppThemeMode
import com.example.ui.components.BannerTone
import com.example.ui.components.EmeraldGeometricBanner
import com.example.ui.components.InlineStatusBanner
import com.example.ui.components.SectionHeader
import com.example.ui.theme.fontFamilies

@Composable
fun AppearanceSettingsScreen(
  appearance: AppAppearanceConfig,
  onThemeModeChange: (AppThemeMode) -> Unit,
  onColorPresetChange: (AppColorPreset) -> Unit,
  onFontPresetChange: (AppFontPreset) -> Unit,
  onFontScaleChange: (AppFontScale) -> Unit,
  onSaveIdentity: (displayName: String, schoolName: String, subtitle: String) -> Unit,
  onResetDefaults: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  var displayName by rememberSaveable(appearance.appDisplayName) { mutableStateOf(appearance.appDisplayName) }
  var schoolName by rememberSaveable(appearance.schoolName) { mutableStateOf(appearance.schoolName) }
  var subtitle by rememberSaveable(appearance.appSubtitle) { mutableStateOf(appearance.appSubtitle) }
  var statusMessage by remember { mutableStateOf<String?>(null) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 640.dp)
        .statusBarsPadding()
        .navigationBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("appearance_back_button"),
        ) {
          Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali")
        }
        Spacer(modifier = Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Tema & Tampilan Aplikasi",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Atur warna, font, mode gelap/terang & identitas aplikasi",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (!statusMessage.isNullOrBlank()) {
        InlineStatusBanner(message = statusMessage.orEmpty(), tone = BannerTone.SUCCESS)
      }

      // Live Preview Card
      EmeraldGeometricBanner {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
              color = Color.White,
              shape = CircleShape,
              modifier = Modifier.size(42.dp),
            ) {
              Image(
                painter = painterResource(id = R.drawable.logo_sdi_attamam),
                contentDescription = "Logo SD Islam At-Tamam",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                  .fillMaxSize()
                  .padding(4.dp),
              )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = displayName.ifBlank { AppAppearanceConfig.DEFAULT_APP_NAME },
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
              )
              Text(
                text = schoolName.ifBlank { AppAppearanceConfig.DEFAULT_SCHOOL_NAME },
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.85f),
              )
            }
          }
          Text(
            text = subtitle.ifBlank { AppAppearanceConfig.DEFAULT_APP_SUBTITLE },
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.90f),
          )
        }
      }

      // Mode Tampilan (Light / Dark / System)
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          SectionHeader(title = "Mode Tampilan")
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AppThemeMode.entries.forEach { mode ->
              val icon = when (mode) {
                AppThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
                AppThemeMode.LIGHT -> Icons.Outlined.LightMode
                AppThemeMode.DARK -> Icons.Outlined.DarkMode
              }
              FilterChip(
                selected = appearance.themeMode == mode,
                onClick = { onThemeModeChange(mode) },
                leadingIcon = {
                  Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = { Text(mode.label, maxLines = 1) },
                modifier = Modifier
                  .weight(1f)
                  .testTag("appearance_mode_${mode.name.lowercase()}"),
              )
            }
          }
        }
      }

      // Color Palette
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Palet Warna Tema", style = MaterialTheme.typography.titleMedium)
          }

          LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(AppColorPreset.entries) { preset ->
              val selected = appearance.colorPreset == preset
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .clickable { onColorPresetChange(preset) }
                  .testTag("appearance_color_${preset.name.lowercase()}"),
              ) {
                Box(
                  modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(preset.swatchHex))
                    .then(
                      if (selected) {
                        Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                      } else {
                        Modifier
                      }
                    ),
                  contentAlignment = Alignment.Center,
                ) {
                  if (selected) {
                    Icon(
                      imageVector = Icons.Outlined.Check,
                      contentDescription = "Terpilih ${preset.label}",
                      tint = Color.White,
                      modifier = Modifier.size(22.dp),
                    )
                  }
                }
                Text(
                  text = preset.label,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                  color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      // Font Family
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.FontDownload, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Jenis Font", style = MaterialTheme.typography.titleMedium)
          }

          AppFontPreset.entries.forEach { preset ->
            val selected = appearance.fontPreset == preset
            val (displayFamily, bodyFamily) = preset.fontFamilies()
            Surface(
              color = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
              },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .clickable { onFontPresetChange(preset) }
                .testTag("appearance_font_${preset.name.lowercase()}"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = preset.label,
                    fontFamily = displayFamily,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = preset.description,
                    fontFamily = bodyFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (selected) {
                  Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = "Terpilih",
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
          }
        }
      }

      // Font Scale
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.TextFields, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Ukuran Teks", style = MaterialTheme.typography.titleMedium)
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AppFontScale.entries.forEach { scale ->
              FilterChip(
                selected = appearance.fontScale == scale,
                onClick = { onFontScaleChange(scale) },
                label = { Text(scale.label) },
                modifier = Modifier
                  .weight(1f)
                  .testTag("appearance_scale_${scale.name.lowercase()}"),
              )
            }
          }
        }
      }

      // App Identity Customization
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          SectionHeader(
            title = "Identitas Aplikasi & Kop Laporan",
            subtitle = "Nama tampil di Beranda, Login, dan header file Excel",
          )

          OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it },
            label = { Text("Nama Tampilan Aplikasi") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("appearance_app_name_input"),
          )
          OutlinedTextField(
            value = schoolName,
            onValueChange = { schoolName = it },
            label = { Text("Nama Sekolah / Instansi") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("appearance_school_name_input"),
          )
          OutlinedTextField(
            value = subtitle,
            onValueChange = { subtitle = it },
            label = { Text("Subjudul / Slogan") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("appearance_subtitle_input"),
          )

          Button(
            onClick = {
              onSaveIdentity(displayName, schoolName, subtitle)
              statusMessage = "Identitas aplikasi berhasil disimpan."
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("appearance_save_identity_button"),
          ) {
            Text("Simpan Identitas Aplikasi", fontWeight = FontWeight.SemiBold)
          }
        }
      }

      OutlinedButton(
        onClick = {
          onResetDefaults()
          displayName = AppAppearanceConfig.DEFAULT_APP_NAME
          schoolName = AppAppearanceConfig.DEFAULT_SCHOOL_NAME
          subtitle = AppAppearanceConfig.DEFAULT_APP_SUBTITLE
          statusMessage = "Tampilan dikembalikan ke pengaturan default."
        },
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("appearance_reset_button"),
      ) {
        Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Reset ke Tema Default")
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}
