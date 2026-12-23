package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.Profile
import com.example.ui.components.BannerTone
import com.example.ui.components.InlineStatusBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.util.UiState
import com.example.util.dataOrNull
import com.example.viewmodel.ProfileUiState

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.example.data.local.AppThemeMode
import com.example.ui.components.ThemeModeToggleButton
import com.example.notifications.AttendanceReminderScheduler

@Composable
fun ProfileScreen(
  fallbackProfile: Profile?,
  userEmail: String?,
  uiState: ProfileUiState,
  remindersEnabled: Boolean,
  reminderScheduleSummary: String,
  onToggleReminders: (Boolean) -> Unit,
  onSetThemeMode: (AppThemeMode) -> Unit,
  onUpdateProfile: (fullName: String, nip: String?, department: String) -> Unit,
  onEnrollOrUpdateFace: () -> Unit,
  onSignOut: () -> Unit,
  onClearMessage: () -> Unit,
) {
  val context = LocalContext.current
  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { }
  val profile = uiState.profileState.dataOrNull() ?: fallbackProfile
  var showEditDialog by remember { mutableStateOf(false) }
  var showLogoutConfirm by remember { mutableStateOf(false) }

  if (showEditDialog && profile != null) {
    var editName by rememberSaveable { mutableStateOf(profile.fullName) }
    var editNip by rememberSaveable { mutableStateOf(profile.nip.orEmpty()) }
    var editDepartment by rememberSaveable { mutableStateOf(profile.department) }

    AlertDialog(
      onDismissRequest = { showEditDialog = false },
      title = { Text("Edit Profil") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = editName,
            onValueChange = { editName = it },
            label = { Text("Nama Lengkap") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = editNip,
            onValueChange = { editNip = it },
            label = { Text("NIP / NIY") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = editDepartment,
            onValueChange = { editDepartment = it },
            label = { Text("Unit / Mata Pelajaran") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onUpdateProfile(editName, editNip, editDepartment)
            showEditDialog = false
          },
          modifier = Modifier.testTag("profile_save_edit_button"),
        ) { Text("Simpan") }
      },
      dismissButton = {
        TextButton(onClick = { showEditDialog = false }) { Text("Batal") }
      },
    )
  }

  if (showLogoutConfirm) {
    AlertDialog(
      onDismissRequest = { showLogoutConfirm = false },
      title = { Text("Keluar dari Akun?") },
      text = { Text("Anda perlu masuk kembali untuk melakukan presensi harian.") },
      confirmButton = {
        Button(
          onClick = {
            showLogoutConfirm = false
            onSignOut()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("profile_confirm_logout_button"),
        ) { Text("Keluar") }
      },
      dismissButton = {
        TextButton(onClick = { showLogoutConfirm = false }) { Text("Batal") }
      },
    )
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp)
        .verticalScroll(rememberScrollState())
        .statusBarsPadding()
        .padding(horizontal = 20.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Profil Saya",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        ThemeModeToggleButton(
          onSetThemeMode = onSetThemeMode,
          testTag = "profile_theme_toggle_button",
        )
      }

      when (val state = uiState.updateState) {
        is UiState.Error -> InlineStatusBanner(message = state.message, tone = BannerTone.ERROR)
        is UiState.Success -> InlineStatusBanner(message = state.data, tone = BannerTone.SUCCESS)
        else -> Unit
      }

      when (val state = uiState.enrollmentState) {
        is UiState.Error -> InlineStatusBanner(message = state.message, tone = BannerTone.ERROR)
        is UiState.Success -> InlineStatusBanner(message = state.data, tone = BannerTone.SUCCESS)
        else -> Unit
      }

      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(22.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier = Modifier
              .size(92.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            if (!uiState.signedAvatarUrl.isNullOrBlank()) {
              AsyncImage(
                model = uiState.signedAvatarUrl,
                contentDescription = "Foto profil pengguna",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            } else {
              Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = "Avatar default",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp),
              )
            }
          }

          Text(
            text = profile?.fullName?.takeIf { it.isNotBlank() } ?: "Pengguna At-Tamam",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )

          StatusPill(
            label = if (profile?.isAdmin == true) "Admin Sekolah" else "Guru / Tendik",
            background = MaterialTheme.colorScheme.primaryContainer,
            foreground = MaterialTheme.colorScheme.onPrimaryContainer,
          )

          OutlinedButton(
            onClick = {
              onClearMessage()
              showEditDialog = true
            },
            enabled = profile != null,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .height(48.dp)
              .testTag("profile_edit_button"),
          ) {
            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Edit Data Profil")
          }
        }
      }

      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          ProfileInfoRow(Icons.Outlined.Badge, "NIP / NIY", profile?.nip?.takeIf { it.isNotBlank() } ?: "-")
          HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
          ProfileInfoRow(Icons.Outlined.WorkOutline, "Unit / Mapel", profile?.department ?: "-")
          HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
          ProfileInfoRow(Icons.Outlined.Email, "Email", userEmail ?: "-")
          HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
          ProfileInfoRow(Icons.Outlined.Shield, "Peran Akun", if (profile?.isAdmin == true) "Administrator" else "Pegawai")
        }
      }

      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Outlined.Face,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Data Wajah (Biometrik)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
            }
            val enrolled = profile?.hasFaceEnrolled == true
            StatusPill(
              label = if (enrolled) "Terdaftar" else "Belum Ada",
              background = if (enrolled) StatusSuccessContainer else StatusWarningContainer,
              foreground = if (enrolled) StatusSuccess else StatusWarning,
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = if (profile?.hasFaceEnrolled == true) {
                Icons.Outlined.CheckCircle
              } else {
                Icons.Outlined.WarningAmber
              },
              contentDescription = null,
              tint = if (profile?.hasFaceEnrolled == true) StatusSuccess else StatusWarning,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (profile?.hasFaceEnrolled == true) {
                "Vektor wajah tersimpan aman di Supabase. Anda dapat memperbaruinya kapan saja."
              } else {
                "Rekam wajah Anda terlebih dahulu agar fitur absensi kamera aktif."
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Button(
            onClick = {
              onClearMessage()
              onEnrollOrUpdateFace()
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("profile_update_face_button"),
          ) {
            Icon(Icons.Outlined.Face, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (profile?.hasFaceEnrolled == true) "Perbarui Data Wajah" else "Daftarkan Wajah",
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }

      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Outlined.NotificationsActive,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = "Notifikasi Pengingat Absen",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = if (remindersEnabled) {
                  "Aktif • $reminderScheduleSummary"
                } else {
                  "Nonaktif"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Spacer(modifier = Modifier.width(12.dp))
          Switch(
            checked = remindersEnabled,
            onCheckedChange = { enabled ->
              onToggleReminders(enabled)
              if (enabled &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !AttendanceReminderScheduler.hasNotificationPermission(context)
              ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              }
            },
            modifier = Modifier.testTag("profile_reminders_toggle_switch"),
          )
        }
      }

      OutlinedButton(
        onClick = { showLogoutConfirm = true },
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("profile_logout_button"),
      ) {
        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Keluar dari Akun", fontWeight = FontWeight.SemiBold)
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

@Composable
private fun ProfileInfoRow(
  icon: ImageVector,
  label: String,
  value: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Surface(
      color = MaterialTheme.colorScheme.surfaceVariant,
      shape = RoundedCornerShape(10.dp),
      modifier = Modifier.size(38.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      }
    }
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}
