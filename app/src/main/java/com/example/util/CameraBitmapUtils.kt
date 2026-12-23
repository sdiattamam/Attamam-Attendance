package com.example.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.camera.core.ImageProxy
import java.io.ByteArrayOutputStream

object CameraBitmapUtils {
  fun imageProxyToBitmap(imageProxy: ImageProxy, mirrorHorizontal: Boolean = true): Bitmap {
    val buffer = imageProxy.planes[0].buffer
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
      ?: throw IllegalStateException("Gagal memproses gambar dari kamera.")

    val rotation = imageProxy.imageInfo.rotationDegrees.toFloat()
    val matrix = Matrix().apply {
      if (rotation != 0f) {
        postRotate(rotation)
      }
      if (mirrorHorizontal) {
        postScale(-1f, 1f)
      }
    }

    val transformed = Bitmap.createBitmap(
      decoded,
      0,
      0,
      decoded.width,
      decoded.height,
      matrix,
      true,
    )
    if (transformed !== decoded) {
      decoded.recycle()
    }
    return transformed
  }

  fun compressToJpeg(bitmap: Bitmap, maxDimension: Int = 720, quality: Int = 82): ByteArray {
    val scaled = scaleDownIfNeeded(bitmap, maxDimension)
    val output = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(40, 95), output)
    if (scaled !== bitmap) {
      scaled.recycle()
    }
    return output.toByteArray()
  }

  private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
    val width = bitmap.width
    val height = bitmap.height
    if (width <= maxDimension && height <= maxDimension) return bitmap
    val ratio = width.toFloat() / height.toFloat()
    val (targetW, targetH) = if (width >= height) {
      maxDimension to (maxDimension / ratio).toInt().coerceAtLeast(1)
    } else {
      (maxDimension * ratio).toInt().coerceAtLeast(1) to maxDimension
    }
    return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
  }
}
