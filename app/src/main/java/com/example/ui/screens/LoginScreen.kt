package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WifiFind
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.BannerTone
import com.example.ui.components.InlineStatusBanner
import com.example.ui.theme.LocalAppAppearance
import com.example.util.UiState
import com.example.util.isLoading
import com.example.viewmodel.AuthUiState

@Composable
fun LoginScreen(
  uiState: AuthUiState,
  onSignIn: (email: String, password: String) -> Unit,
  onNavigateToRegister: () -> Unit,
  onTestConnection: () -> Unit,
  onClearMessage: () -> Unit,
) {
  var email by rememberSaveable { mutableStateOf("") }
  var password by rememberSaveable { mutableStateOf("") }
  var passwordVisible by rememberSaveable { mutableStateOf(false) }
  val focusManager = LocalFocusManager.current

  val isBusy = uiState.authActionState.isLoading

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .imePadding(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 520.dp)
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(280.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.bg_school_building),
          contentDescription = "Foto gedung SD Islam At-Tamam",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colorStops = arrayOf(
                  0.0f to Color.Black.copy(alpha = 0.14f),
                  0.45f to Color.Black.copy(alpha = 0.36f),
                  1.0f to MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                )
              )
            )
        )
        Column(
          modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
          verticalArrangement = Arrangement.Bottom,
        ) {
          Surface(
            color = Color.White,
            shape = CircleShape,
            shadowElevation = 4.dp,
            modifier = Modifier.size(68.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.logo_sdi_attamam),
              contentDescription = "Logo SD Islam At-Tamam",
              contentScale = ContentScale.Fit,
              modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            )
          }
          Spacer(modifier = Modifier.height(12.dp))
          val appearance = LocalAppAppearance.current
          Text(
            text = appearance.appDisplayName,
            style = MaterialTheme.typography.displayMedium,
            color = Color.White,
          )
          Text(
            text = "${appearance.appSubtitle}\n${appearance.schoolName}",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.90f),
          )
        }
      }

      Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        tonalElevation = 1.dp,
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 0.dp),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 24.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Column {
            Text(
              text = "Assalamu'alaikum, Selamat Datang",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Masuk menggunakan akun sekolah Anda untuk melakukan presensi harian.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          AnimatedVisibility(visible = !uiState.isSupabaseConfigured) {
            InlineStatusBanner(
              message = "Backend Supabase belum dikonfigurasi. Tambahkan SUPABASE_URL dan SUPABASE_ANON_KEY melalui panel Secrets.",
              tone = BannerTone.WARNING,
            )
          }

          when (val state = uiState.authActionState) {
            is UiState.Error -> InlineStatusBanner(
              message = state.message,
              tone = BannerTone.ERROR,
            )
            is UiState.Success -> InlineStatusBanner(
              message = state.data,
              tone = BannerTone.SUCCESS,
            )
            else -> Unit
          }

          OutlinedTextField(
            value = email,
            onValueChange = {
              email = it
              if (uiState.authActionState !is UiState.Idle) onClearMessage()
            },
            label = { Text("Email Sekolah") },
            placeholder = { Text("nama@sdiattamam.sch.id") },
            leadingIcon = {
              Icon(
                imageVector = Icons.Outlined.Email,
                contentDescription = null,
              )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
              keyboardType = KeyboardType.Email,
              imeAction = ImeAction.Next,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("login_email_input"),
          )

          OutlinedTextField(
            value = password,
            onValueChange = {
              password = it
              if (uiState.authActionState !is UiState.Idle) onClearMessage()
            },
            label = { Text("Kata Sandi") },
            leadingIcon = {
              Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
              )
            },
            trailingIcon = {
              IconButton(
                onClick = { passwordVisible = !passwordVisible },
                modifier = Modifier.testTag("login_toggle_password_button"),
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
              imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
              onDone = {
                focusManager.clearFocus()
                if (!isBusy) onSignIn(email, password)
              }
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("login_password_input"),
          )

          Spacer(modifier = Modifier.height(4.dp))

          Button(
            onClick = {
              focusManager.clearFocus()
              onSignIn(email, password)
            },
            enabled = !isBusy,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("login_submit_button"),
          ) {
            if (isBusy) {
              CircularProgressIndicator(
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp,
                modifier = Modifier.size(22.dp),
              )
            } else {
              Text(
                text = "Masuk ke Aplikasi",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Belum memiliki akun guru?",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(
              onClick = {
                onClearMessage()
                onNavigateToRegister()
              },
              modifier = Modifier.testTag("login_register_link"),
            ) {
              Text(
                text = "Daftar",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

          OutlinedButton(
            onClick = {
              focusManager.clearFocus()
              onTestConnection()
            },
            enabled = !uiState.connectionTestState.isLoading,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("login_test_connection_button"),
          ) {
            if (uiState.connectionTestState.isLoading) {
              CircularProgressIndicator(
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Menguji Koneksi...")
            } else {
              Icon(
                imageVector = Icons.Outlined.WifiFind,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Tes Koneksi Server")
            }
          }

          when (val connState = uiState.connectionTestState) {
            is UiState.Success -> {
              val result = connState.data
              val tone = when {
                result.isConnected && result.isSchemaReady -> BannerTone.SUCCESS
                result.isConnected -> BannerTone.WARNING
                else -> BannerTone.ERROR
              }
              InlineStatusBanner(message = result.message, tone = tone)
            }
            is UiState.Error -> InlineStatusBanner(
              message = connState.message,
              tone = BannerTone.ERROR,
            )
            else -> Unit
          }
        }
      }
    }
  }
}
