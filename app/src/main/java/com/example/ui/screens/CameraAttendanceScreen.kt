package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.Profile
import com.example.ui.components.BannerTone
import com.example.ui.components.InlineStatusBanner
import com.example.util.CameraBitmapUtils
import com.example.util.FaceAnalysisResult
import com.example.util.FaceAnalyzer
import com.example.util.FaceEmbeddingHelper
import com.example.util.LivenessPrompt
import com.example.util.LocationHelper
import com.example.util.UiState
import com.example.util.isLoading
import com.example.viewmodel.AttendanceUiState
import com.example.viewmodel.ProfileUiState
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class CameraMode(val routeArg: String, val title: String) {
  CLOCK_IN("clock_in", "Absensi Masuk"),
  CLOCK_OUT("clock_out", "Absensi Pulang"),
  ENROLL("enroll", "Pendaftaran Wajah");

  companion object {
    fun fromRouteArg(arg: String): CameraMode =
      entries.firstOrNull { it.routeArg.equals(arg, ignoreCase = true) } ?: CLOCK_IN
  }
}

@Composable
fun CameraAttendanceScreen(
  mode: CameraMode,
  userId: String?,
  profile: Profile?,
  attendanceUiState: AttendanceUiState,
  profileUiState: ProfileUiState,
  onSubmitClockIn: (probeEmbedding: FloatArray, photoBytes: ByteArray?, locationHelper: LocationHelper) -> Unit,
  onSubmitClockOut: (probeEmbedding: FloatArray, locationHelper: LocationHelper) -> Unit,
  onSubmitEnrollment: (embedding: FloatArray, avatarBytes: ByteArray?) -> Unit,
  onVerifyLocation: (LocationHelper) -> Unit,
  onClearStates: () -> Unit,
  onSuccessDone: () -> Unit,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val scope = rememberCoroutineScope()

  val requiredPermissions = remember(mode) {
    if (mode == CameraMode.ENROLL) {
      arrayOf(Manifest.permission.CAMERA)
    } else {
      arrayOf(
        Manifest.permission.CAMERA,
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
      )
    }
  }

  fun hasCameraPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
      PackageManager.PERMISSION_GRANTED

  fun hasLocationPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED ||
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED

  var cameraGranted by remember { mutableStateOf(hasCameraPermission()) }
  var locationGranted by remember { mutableStateOf(hasLocationPermission()) }
  var analysisResult by remember { mutableStateOf(FaceAnalysisResult()) }
  var isCapturing by remember { mutableStateOf(false) }
  var localError by remember { mutableStateOf<String?>(null) }

  val locationHelper = remember(context) { LocationHelper(context) }
  val embeddingHelper = remember(context) { FaceEmbeddingHelper(context) }
  val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
  val imageCapture = remember {
    ImageCapture.Builder()
      .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
      .build()
  }
  val faceAnalyzer = remember {
    FaceAnalyzer(
      onResult = { analysisResult = it },
      onError = { localError = "Deteksi wajah terkendala: ${it.localizedMessage}" },
    )
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions()
  ) { results ->
    cameraGranted = results[Manifest.permission.CAMERA] == true || hasCameraPermission()
    locationGranted =
      results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
        results[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
        hasLocationPermission()
    if (mode != CameraMode.ENROLL && locationGranted) {
      onVerifyLocation(locationHelper)
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      faceAnalyzer.close()
      embeddingHelper.close()
      analyzerExecutor.shutdown()
    }
  }

  LaunchedEffect(Unit) {
    onClearStates()
    if (!cameraGranted || (mode != CameraMode.ENROLL && !locationGranted)) {
      permissionLauncher.launch(requiredPermissions)
    } else if (mode != CameraMode.ENROLL) {
      onVerifyLocation(locationHelper)
    }
  }

  val activeSubmitError = when (mode) {
    CameraMode.ENROLL -> (profileUiState.enrollmentState as? UiState.Error)?.message
    else -> (attendanceUiState.attendanceSubmitState as? UiState.Error)?.message
  }
  val activeSubmitSuccess = when (mode) {
    CameraMode.ENROLL -> profileUiState.enrollmentState is UiState.Success
    else -> attendanceUiState.attendanceSubmitState is UiState.Success
  }
  val isSubmitting = when (mode) {
    CameraMode.ENROLL -> profileUiState.enrollmentState.isLoading
    else -> attendanceUiState.attendanceSubmitState.isLoading
  }

  LaunchedEffect(activeSubmitSuccess) {
    if (activeSubmitSuccess) {
      onSuccessDone()
    }
  }

  val overlayColor by animateColorAsState(
    targetValue = when {
      analysisResult.livenessPassed -> Color(0xFF28C780)
      analysisResult.faceCount == 1 -> Color(0xFFF3B842)
      else -> Color.White.copy(alpha = 0.85f)
    },
    label = "oval_border_color",
  )

  fun triggerCaptureAndSubmit() {
    if (isCapturing || isSubmitting) return
    if (userId.isNullOrBlank()) {
      localError = "Sesi pengguna tidak ditemukan. Silakan masuk kembali."
      return
    }
    if (!embeddingHelper.isModelAvailable) {
      localError = "File model mobilefacenet.tflite belum tersedia di app/src/main/assets/."
      return
    }

    isCapturing = true
    localError = null
    imageCapture.takePicture(
      ContextCompat.getMainExecutor(context),
      object : ImageCapture.OnImageCapturedCallback() {
        override fun onCaptureSuccess(image: ImageProxy) {
          scope.launch {
            try {
              val processed = withContext(Dispatchers.Default) {
                val fullBitmap = CameraBitmapUtils.imageProxyToBitmap(image, mirrorHorizontal = true)
                val cropBox = analysisResult.boundingBox
                val faceBitmap = if (cropBox != null) {
                  embeddingHelper.cropFace(fullBitmap, cropBox)
                } else {
                  fullBitmap
                }
                val embeddingResult = embeddingHelper.extractEmbedding(faceBitmap)
                val photoBytes = CameraBitmapUtils.compressToJpeg(fullBitmap)
                if (faceBitmap !== fullBitmap) faceBitmap.recycle()
                fullBitmap.recycle()
                embeddingResult.getOrThrow() to photoBytes
              }
              val (embedding, photoBytes) = processed
              when (mode) {
                CameraMode.ENROLL -> onSubmitEnrollment(embedding, photoBytes)
                CameraMode.CLOCK_IN -> onSubmitClockIn(embedding, photoBytes, locationHelper)
                CameraMode.CLOCK_OUT -> onSubmitClockOut(embedding, locationHelper)
              }
            } catch (e: Exception) {
              localError = e.localizedMessage ?: "Gagal memproses foto wajah."
            } finally {
              image.close()
              isCapturing = false
            }
          }
        }

        override fun onError(exception: ImageCaptureException) {
          localError = "Gagal mengambil gambar: ${exception.localizedMessage}"
          isCapturing = false
        }
      },
    )
  }

  val needsLocation = mode != CameraMode.ENROLL
  val permissionsReady = cameraGranted && (!needsLocation || locationGranted)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black),
  ) {
    if (permissionsReady) {
      AndroidView(
        factory = { viewContext ->
          val previewView = PreviewView(viewContext).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
          }
          val cameraProviderFuture = ProcessCameraProvider.getInstance(viewContext)
          cameraProviderFuture.addListener(
            {
              val cameraProvider = cameraProviderFuture.get()
              val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
              }
              val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { it.setAnalyzer(analyzerExecutor, faceAnalyzer) }

              runCatching {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                  lifecycleOwner,
                  CameraSelector.DEFAULT_FRONT_CAMERA,
                  preview,
                  imageCapture,
                  analysis,
                )
              }.onFailure { err ->
                localError = "Tidak dapat membuka kamera depan: ${err.localizedMessage}"
              }
            },
            ContextCompat.getMainExecutor(viewContext),
          )
          previewView
        },
        modifier = Modifier.fillMaxSize(),
      )

      Canvas(modifier = Modifier.fillMaxSize()) {
        val ovalWidth = size.width * 0.68f
        val ovalHeight = ovalWidth * 1.28f
        val left = (size.width - ovalWidth) / 2f
        val top = (size.height - ovalHeight) / 2.2f
        drawRoundRect(
          color = overlayColor,
          topLeft = Offset(left, top),
          size = Size(ovalWidth, ovalHeight),
          cornerRadius = CornerRadius(ovalWidth / 2f, ovalHeight / 2f),
          style = Stroke(width = 6.dp.toPx()),
        )
      }
    } else {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Outlined.CameraAlt,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(56.dp),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = "Izin Kamera & Lokasi Diperlukan",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = if (needsLocation) {
            "Berikan izin kamera depan dan lokasi GPS untuk memverifikasi wajah serta area SD Islam At-Tamam."
          } else {
            "Berikan izin kamera depan untuk merekam data wajah Anda."
          },
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
          onClick = { permissionLauncher.launch(requiredPermissions) },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("camera_grant_permission_button"),
        ) {
          Text("Berikan Izin")
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
          onClick = onBack,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        ) {
          Text("Kembali")
        }
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Surface(
        color = Color.Black.copy(alpha = 0.50f),
        shape = CircleShape,
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("camera_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Kembali",
            tint = Color.White,
          )
        }
      }

      Surface(
        color = Color.Black.copy(alpha = 0.55f),
        shape = RoundedCornerShape(50),
      ) {
        Text(
          text = mode.title,
          style = MaterialTheme.typography.titleSmall,
          color = Color.White,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
      }

      Surface(
        color = Color.Black.copy(alpha = 0.50f),
        shape = CircleShape,
      ) {
        IconButton(
          onClick = {
            faceAnalyzer.resetLiveness()
            localError = null
            if (needsLocation && locationGranted) {
              onVerifyLocation(locationHelper)
            }
          },
          modifier = Modifier.testTag("camera_reset_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Refresh,
            contentDescription = "Ulangi pemindaian",
            tint = Color.White,
          )
        }
      }
    }

    if (permissionsReady) {
      Column(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .background(
            Color.Black.copy(alpha = 0.68f),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
          )
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (!embeddingHelper.isModelAvailable) {
          InlineStatusBanner(
            message = "Model mobilefacenet.tflite belum ditambahkan di app/src/main/assets/. Letakkan file model untuk mengaktifkan pencocokan wajah.",
            tone = BannerTone.WARNING,
          )
        }

        val errorToShow = localError ?: activeSubmitError
        if (!errorToShow.isNullOrBlank()) {
          InlineStatusBanner(message = errorToShow, tone = BannerTone.ERROR)
        }

        if (needsLocation) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            val geo = attendanceUiState.geofenceStatus
            val icon = when {
              geo == null -> Icons.Outlined.LocationOn
              geo.insideSchoolRadius -> Icons.Outlined.CheckCircle
              else -> Icons.Outlined.WarningAmber
            }
            val tint = when {
              geo == null -> Color.White.copy(alpha = 0.8f)
              geo.insideSchoolRadius -> Color(0xFF4CD99B)
              else -> Color(0xFFFFB74D)
            }
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = when {
                attendanceUiState.locationCheckState.isLoading -> "Memeriksa lokasi GPS..."
                geo == null -> "Menunggu koordinat GPS sekolah"
                geo.insideSchoolRadius ->
                  "Dalam radius ${geo.locationName} (${LocationHelper.formatMetersId(geo.distanceInMeters)})"
                else ->
                  "Di luar radius (${LocationHelper.formatMetersId(geo.distanceInMeters)} / maks ${geo.radiusLimitMeters} m)"
              },
              style = MaterialTheme.typography.bodySmall,
              color = tint,
            )
          }
        }

        Surface(
          color = Color.White.copy(alpha = 0.14f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = if (analysisResult.prompt == LivenessPrompt.READY && mode == CameraMode.ENROLL) {
              "Wajah siap direkam. Tekan tombol di bawah."
            } else {
              analysisResult.prompt.message
            },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          )
        }

        Button(
          onClick = { triggerCaptureAndSubmit() },
          enabled = analysisResult.livenessPassed && !isCapturing && !isSubmitting && embeddingHelper.isModelAvailable,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("camera_capture_submit_button"),
        ) {
          if (isCapturing || isSubmitting) {
            CircularProgressIndicator(
              color = MaterialTheme.colorScheme.onPrimary,
              strokeWidth = 2.dp,
              modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text("Memproses...")
          } else {
            Text(
              text = when (mode) {
                CameraMode.ENROLL -> "Simpan Data Wajah"
                CameraMode.CLOCK_IN -> "Verifikasi & Absen Masuk"
                CameraMode.CLOCK_OUT -> "Verifikasi & Absen Pulang"
              },
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }

        if (mode != CameraMode.ENROLL && profile?.hasFaceEnrolled != true) {
          Text(
            text = "Catatan: Data wajah Anda belum terdaftar. Daftarkan wajah terlebih dahulu melalui Profil.",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFFFD580),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }
  }
}
