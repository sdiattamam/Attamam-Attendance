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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.components.BannerTone
import com.example.ui.components.InlineStatusBanner
import com.example.util.UiState
import com.example.util.isLoading
import com.example.viewmodel.AuthUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterEnrollmentScreen(
  uiState: AuthUiState,
  onRegister: (email: String, password: String, fullName: String, nip: String, department: String) -> Unit,
  onOpenFaceEnrollment: () -> Unit,
  onBack: () -> Unit,
  onClearMessage: () -> Unit,
) {
  var fullName by rememberSaveable { mutableStateOf("") }
  var nip by rememberSaveable { mutableStateOf("") }
  var department by rememberSaveable { mutableStateOf("Guru Kelas") }
  var email by rememberSaveable { mutableStateOf("") }
  var password by rememberSaveable { mutableStateOf("") }
  var confirmPassword by rememberSaveable { mutableStateOf("") }
  var passwordVisible by rememberSaveable { mutableStateOf(false) }
  var localError by rememberSaveable { mutableStateOf<String?>(null) }

  val isBusy = uiState.authActionState.isLoading
  val showEnrollmentStep = uiState.isAuthenticated && uiState.profile?.hasFaceEnrolled != true

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = if (showEnrollmentStep) "Registrasi Wajah" else "Daftar Akun Guru",
            style = MaterialTheme.typography.titleLarge,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("register_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
              contentDescription = "Kembali",
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
        modifier = Modifier.statusBarsPadding(),
      )
    },
    containerColor = MaterialTheme.colorScheme.background,
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .imePadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 540.dp)
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        StepIndicatorRow(activeStep = if (showEnrollmentStep) 2 else 1)

        if (showEnrollmentStep) {
          Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(84.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Outlined.Face,
                  contentDescription = "Ikon pendaftaran wajah",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(44.dp),
                )
              }
              Text(
                text = "Daftarkan Wajah Anda",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Perekaman wajah awal diperlukan agar sistem dapat memverifikasi kehadiran Anda secara akurat dan mencegah titip absen.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              InlineStatusBanner(
                message = "Pastikan ruangan terang, lepas masker/kacamata gelap, dan hadapkan wajah lurus ke kamera.",
                tone = BannerTone.INFO,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Button(
                onClick = onOpenFaceEnrollment,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(52.dp)
                  .testTag("start_enrollment_camera_button"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Face,
                  contentDescription = null,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Mulai Rekam Wajah")
              }
              OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("skip_enrollment_button"),
              ) {
                Text("Lewati Sementara")
              }
            }
          }
        } else {
          if (!localError.isNullOrBlank()) {
            InlineStatusBanner(message = localError.orEmpty(), tone = BannerTone.ERROR)
          }

          when (val state = uiState.authActionState) {
            is UiState.Error -> InlineStatusBanner(message = state.message, tone = BannerTone.ERROR)
            is UiState.Success -> InlineStatusBanner(message = state.data, tone = BannerTone.SUCCESS)
            else -> Unit
          }

          OutlinedTextField(
            value = fullName,
            onValueChange = {
              fullName = it
              localError = null
              onClearMessage()
            },
            label = { Text("Nama Lengkap") },
            placeholder = { Text("Contoh: Ahmad Fauzi, S.Pd.") },
            leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("register_fullname_input"),
          )

          OutlinedTextField(
            value = nip,
            onValueChange = {
              nip = it
              localError = null
            },
            label = { Text("NIP / NIY") },
            placeholder = { Text("Nomor induk pegawai") },
            leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
              keyboardType = KeyboardType.Number,
              imeAction = ImeAction.Next,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("register_nip_input"),
          )

          OutlinedTextField(
            value = department,
            onValueChange = {
              department = it
              localError = null
            },
            label = { Text("Unit / Mata Pelajaran") },
            placeholder = { Text("Guru Kelas / PAI / TU") },
            leadingIcon = { Icon(Icons.Outlined.WorkOutline, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("register_department_input"),
          )

          OutlinedTextField(
            value = email,
            onValueChange = {
              email = it
              localError = null
              onClearMessage()
            },
            label = { Text("Email") },
            placeholder = { Text("nama@sdiattamam.sch.id") },
            leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
              keyboardType = KeyboardType.Email,
              imeAction = ImeAction.Next,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("register_email_input"),
          )

          OutlinedTextField(
            value = password,
            onValueChange = {
              password = it
              localError = null
              onClearMessage()
            },
            label = { Text("Kata Sandi") },
            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
            trailingIcon = {
              IconButton(
                onClick = { passwordVisible = !passwordVisible },
                modifier = Modifier.testTag("register_toggle_password_button"),
              ) {
                Icon(
                  imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                  contentDescription = if (passwordVisible) "Sembunyikan kata sandi" else "Tampilkan kata sandi",
                )
              }
            },
            singleLine = true,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
              keyboardType = KeyboardType.Password,
              imeAction = ImeAction.Next,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("register_password_input"),
          )

          OutlinedTextField(
            value = confirmPassword,
            onValueChange = {
              confirmPassword = it
              localError = null
            },
            label = { Text("Konfirmasi Kata Sandi") },
            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
            singleLine = true,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
              keyboardType = KeyboardType.Password,
              imeAction = ImeAction.Done,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("register_confirm_password_input"),
          )

          Spacer(modifier = Modifier.height(6.dp))

          Button(
            onClick = {
              if (password != confirmPassword) {
                localError = "Konfirmasi kata sandi tidak cocok."
                return@Button
              }
              onRegister(email, password, fullName, nip, department)
            },
            enabled = !isBusy,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("register_submit_button"),
          ) {
            if (isBusy) {
              CircularProgressIndicator(
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp,
                modifier = Modifier.size(22.dp),
              )
            } else {
              Text(
                text = "Buat Akun & Lanjutkan",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StepIndicatorRow(activeStep: Int) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    StepPill(number = "1", label = "Data Akun", isActive = activeStep == 1, modifier = Modifier.weight(1f))
    StepPill(number = "2", label = "Rekam Wajah", isActive = activeStep == 2, modifier = Modifier.weight(1f))
  }
}

@Composable
private fun StepPill(
  number: String,
  label: String,
  isActive: Boolean,
  modifier: Modifier = Modifier,
) {
  val bg = if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
  val fg = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
  Surface(
    color = bg,
    shape = RoundedCornerShape(12.dp),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Surface(
        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
        shape = CircleShape,
        modifier = Modifier.size(22.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = number,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimary,
          )
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = fg,
        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
      )
    }
  }
}
