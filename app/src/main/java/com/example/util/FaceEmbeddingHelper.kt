package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import java.io.Closeable
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.sqrt
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.tensorflow.lite.Interpreter

data class FaceMatchResult(
  val similarity: Float,
  val threshold: Float,
  val isMatched: Boolean,
)

class FaceEmbeddingHelper(
  context: Context,
  private val modelAssetName: String = DEFAULT_MODEL_ASSET,
  private val inputSize: Int = DEFAULT_INPUT_SIZE,
) : Closeable {

  private val interpreter: Interpreter? = loadInterpreterSafely(context.applicationContext)
  private val embeddingSize: Int =
    runCatching {
      interpreter?.getOutputTensor(0)?.shape()?.lastOrNull() ?: DEFAULT_EMBEDDING_SIZE
    }.getOrDefault(DEFAULT_EMBEDDING_SIZE)

  val isModelAvailable: Boolean
    get() = interpreter != null

  private fun loadInterpreterSafely(appContext: Context): Interpreter? {
    return runCatching {
      val buffer = mapAssetFile(appContext, modelAssetName)
      val options = Interpreter.Options().apply {
        setNumThreads(4)
      }
      Interpreter(buffer, options)
    }.getOrNull()
  }

  private fun mapAssetFile(appContext: Context, assetName: String): MappedByteBuffer {
    appContext.assets.openFd(assetName).use { descriptor ->
      FileInputStream(descriptor.fileDescriptor).use { inputStream ->
        val channel = inputStream.channel
        return channel.map(
          FileChannel.MapMode.READ_ONLY,
          descriptor.startOffset,
          descriptor.declaredLength,
        )
      }
    }
  }

  fun cropFace(source: Bitmap, boundingBox: Rect, paddingRatio: Float = 0.15f): Bitmap {
    val padX = (boundingBox.width() * paddingRatio).toInt()
    val padY = (boundingBox.height() * paddingRatio).toInt()
    val left = (boundingBox.left - padX).coerceIn(0, (source.width - 1).coerceAtLeast(0))
    val top = (boundingBox.top - padY).coerceIn(0, (source.height - 1).coerceAtLeast(0))
    val right = (boundingBox.right + padX).coerceIn(left + 1, source.width)
    val bottom = (boundingBox.bottom + padY).coerceIn(top + 1, source.height)
    return Bitmap.createBitmap(source, left, top, right - left, bottom - top)
  }

  fun extractEmbedding(faceBitmap: Bitmap): Result<FloatArray> {
    val activeInterpreter = interpreter
      ?: return Result.failure(
        IllegalStateException(
          "File model '$modelAssetName' belum tersedia di folder assets. Tambahkan model MobileFaceNet untuk mengaktifkan verifikasi wajah."
        )
      )

    return runCatching {
      val resized = Bitmap.createScaledBitmap(faceBitmap, inputSize, inputSize, true)
      val inputBuffer = bitmapToFloatBuffer(resized)
      val output = Array(1) { FloatArray(embeddingSize) }
      activeInterpreter.run(inputBuffer, output)
      if (resized !== faceBitmap) {
        resized.recycle()
      }
      l2Normalize(output[0])
    }
  }

  private fun bitmapToFloatBuffer(bitmap: Bitmap): ByteBuffer {
    val buffer = ByteBuffer.allocateDirect(1 * inputSize * inputSize * 3 * 4)
    buffer.order(ByteOrder.nativeOrder())
    val pixels = IntArray(inputSize * inputSize)
    bitmap.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)

    for (pixel in pixels) {
      val r = ((pixel shr 16) and 0xFF)
      val g = ((pixel shr 8) and 0xFF)
      val b = (pixel and 0xFF)
      buffer.putFloat((r - 127.5f) / 128f)
      buffer.putFloat((g - 127.5f) / 128f)
      buffer.putFloat((b - 127.5f) / 128f)
    }
    buffer.rewind()
    return buffer
  }

  override fun close() {
    runCatching { interpreter?.close() }
  }

  companion object {
    const val DEFAULT_MODEL_ASSET = "mobilefacenet.tflite"
    const val DEFAULT_INPUT_SIZE = 112
    const val DEFAULT_EMBEDDING_SIZE = 192
    const val DEFAULT_MATCH_THRESHOLD = 0.70f

    private val jsonCodec = Json { ignoreUnknownKeys = true }

    fun l2Normalize(vector: FloatArray): FloatArray {
      var sumSquares = 0.0
      for (value in vector) {
        sumSquares += (value * value).toDouble()
      }
      val norm = sqrt(sumSquares).toFloat()
      if (norm <= 1e-6f) return vector
      return FloatArray(vector.size) { index -> vector[index] / norm }
    }

    fun cosineSimilarity(first: FloatArray, second: FloatArray): Float {
      require(first.isNotEmpty() && first.size == second.size) {
        "Dimensi vektor wajah tidak sesuai (${first.size} vs ${second.size})."
      }
      var dot = 0.0
      var normA = 0.0
      var normB = 0.0
      for (i in first.indices) {
        val a = first[i].toDouble()
        val b = second[i].toDouble()
        dot += a * b
        normA += a * a
        normB += b * b
      }
      val denominator = sqrt(normA) * sqrt(normB)
      if (denominator <= 1e-9) return 0f
      return (dot / denominator).toFloat().coerceIn(-1f, 1f)
    }

    fun compareEmbeddings(
      probe: FloatArray,
      reference: FloatArray,
      threshold: Float = DEFAULT_MATCH_THRESHOLD,
    ): FaceMatchResult {
      val score = cosineSimilarity(probe, reference)
      return FaceMatchResult(
        similarity = score,
        threshold = threshold,
        isMatched = score >= threshold,
      )
    }

    fun serializeEmbedding(embedding: FloatArray): String =
      jsonCodec.encodeToString(embedding.toList())

    fun deserializeEmbedding(rawJson: String): FloatArray {
      val list = jsonCodec.decodeFromString<List<Float>>(rawJson)
      return list.toFloatArray()
    }
  }
}
