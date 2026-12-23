package com.example.util

import android.graphics.Rect
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.io.Closeable
import kotlin.math.abs

enum class LivenessPrompt(val message: String) {
  NO_FACE("Arahkan wajah ke dalam bingkai oval"),
  MULTIPLE_FACES("Pastikan hanya satu wajah di depan kamera"),
  FACE_NOT_CENTERED("Posisikan wajah lurus menghadap kamera"),
  BLINK_PROMPT("Kedipkan mata satu kali untuk verifikasi"),
  READY("Wajah terverifikasi. Memproses absensi..."),
}

data class FaceAnalysisResult(
  val faceCount: Int = 0,
  val boundingBox: Rect? = null,
  val imageWidth: Int = 0,
  val imageHeight: Int = 0,
  val livenessPassed: Boolean = false,
  val eyesCurrentlyClosed: Boolean = false,
  val prompt: LivenessPrompt = LivenessPrompt.NO_FACE,
  val headYaw: Float = 0f,
  val headPitch: Float = 0f,
)

class FaceAnalyzer(
  private val onResult: (FaceAnalysisResult) -> Unit,
  private val onError: (Throwable) -> Unit = {},
) : ImageAnalysis.Analyzer, Closeable {

  private val detector: FaceDetector = FaceDetection.getClient(
    FaceDetectorOptions.Builder()
      .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
      .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
      .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
      .setMinFaceSize(0.25f)
      .enableTracking()
      .build()
  )

  private var eyesClosedInPreviousFrame = false
  private var blinkDetected = false
  private var lastTrackingId: Int? = null

  fun resetLiveness() {
    eyesClosedInPreviousFrame = false
    blinkDetected = false
    lastTrackingId = null
  }

  @OptIn(ExperimentalGetImage::class)
  override fun analyze(imageProxy: ImageProxy) {
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
      imageProxy.close()
      return
    }

    val rotationDegrees = imageProxy.imageInfo.rotationDegrees
    val inputImage = InputImage.fromMediaImage(mediaImage, rotationDegrees)
    val rotatedWidth = if (rotationDegrees == 90 || rotationDegrees == 270) imageProxy.height else imageProxy.width
    val rotatedHeight = if (rotationDegrees == 90 || rotationDegrees == 270) imageProxy.width else imageProxy.height

    detector.process(inputImage)
      .addOnSuccessListener { faces ->
        onResult(evaluateFaces(faces, rotatedWidth, rotatedHeight))
      }
      .addOnFailureListener { error ->
        onError(error)
      }
      .addOnCompleteListener {
        imageProxy.close()
      }
  }

  private fun evaluateFaces(
    faces: List<Face>,
    frameWidth: Int,
    frameHeight: Int,
  ): FaceAnalysisResult {
    if (faces.isEmpty()) {
      resetLiveness()
      return FaceAnalysisResult(faceCount = 0, prompt = LivenessPrompt.NO_FACE)
    }

    if (faces.size > 1) {
      resetLiveness()
      return FaceAnalysisResult(faceCount = faces.size, prompt = LivenessPrompt.MULTIPLE_FACES)
    }

    val face = faces.first()
    val trackingId = face.trackingId
    if (trackingId != null && lastTrackingId != null && trackingId != lastTrackingId) {
      blinkDetected = false
      eyesClosedInPreviousFrame = false
    }
    lastTrackingId = trackingId

    val yaw = face.headEulerAngleY
    val pitch = face.headEulerAngleX
    val isFacingForward = abs(yaw) <= MAX_YAW_DEGREES && abs(pitch) <= MAX_PITCH_DEGREES

    val leftOpenProb = face.leftEyeOpenProbability
    val rightOpenProb = face.rightEyeOpenProbability
    val eyesClosedNow =
      leftOpenProb != null && rightOpenProb != null &&
        leftOpenProb < EYE_CLOSED_THRESHOLD && rightOpenProb < EYE_CLOSED_THRESHOLD
    val eyesOpenNow =
      leftOpenProb != null && rightOpenProb != null &&
        leftOpenProb > EYE_OPEN_THRESHOLD && rightOpenProb > EYE_OPEN_THRESHOLD

    if (eyesClosedNow) {
      eyesClosedInPreviousFrame = true
    } else if (eyesClosedInPreviousFrame && eyesOpenNow) {
      blinkDetected = true
      eyesClosedInPreviousFrame = false
    }

    val prompt = when {
      !isFacingForward -> LivenessPrompt.FACE_NOT_CENTERED
      !blinkDetected -> LivenessPrompt.BLINK_PROMPT
      else -> LivenessPrompt.READY
    }

    return FaceAnalysisResult(
      faceCount = 1,
      boundingBox = face.boundingBox,
      imageWidth = frameWidth,
      imageHeight = frameHeight,
      livenessPassed = isFacingForward && blinkDetected,
      eyesCurrentlyClosed = eyesClosedNow,
      prompt = prompt,
      headYaw = yaw,
      headPitch = pitch,
    )
  }

  override fun close() {
    runCatching { detector.close() }
  }

  companion object {
    private const val MAX_YAW_DEGREES = 18f
    private const val MAX_PITCH_DEGREES = 16f
    private const val EYE_CLOSED_THRESHOLD = 0.25f
    private const val EYE_OPEN_THRESHOLD = 0.65f
  }
}
