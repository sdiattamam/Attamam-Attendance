package com.example.util

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.example.data.model.OfficeLocation
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.suspendCancellableCoroutine

data class GeofenceStatus(
  val insideSchoolRadius: Boolean,
  val distanceInMeters: Double,
  val radiusLimitMeters: Int,
  val locationName: String,
  val latitude: Double,
  val longitude: Double,
)

class LocationHelper(context: Context) {

  private val locationClient =
    LocationServices.getFusedLocationProviderClient(context.applicationContext)

  @SuppressLint("MissingPermission")
  suspend fun fetchLatestLocation(): Location {
    val tokenSource = CancellationTokenSource()
    return suspendCancellableCoroutine { cont ->
      cont.invokeOnCancellation { tokenSource.cancel() }
      runCatching {
        locationClient
          .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token)
          .addOnSuccessListener { current ->
            if (current != null) {
              cont.resume(current)
            } else {
              readCachedLocation(
                onSuccess = { cont.resume(it) },
                onError = { cont.resumeWithException(it) },
              )
            }
          }
          .addOnFailureListener { err ->
            cont.resumeWithException(
              IllegalStateException("Tidak dapat memperoleh lokasi GPS saat ini.", err)
            )
          }
      }.onFailure { err ->
        val wrapped =
          if (err is SecurityException) {
            SecurityException("Akses lokasi belum diizinkan oleh pengguna.", err)
          } else {
            err
          }
        cont.resumeWithException(wrapped)
      }
    }
  }

  @SuppressLint("MissingPermission")
  private fun readCachedLocation(
    onSuccess: (Location) -> Unit,
    onError: (Throwable) -> Unit,
  ) {
    locationClient.lastLocation
      .addOnSuccessListener { cached ->
        if (cached != null) {
          onSuccess(cached)
        } else {
          onError(
            IllegalStateException(
              "Sinyal GPS belum tersedia. Pastikan fitur lokasi aktif lalu coba kembali."
            )
          )
        }
      }
      .addOnFailureListener { err ->
        onError(IllegalStateException("Gagal membaca cache lokasi perangkat.", err))
      }
  }

  fun checkGeofence(
    userLatitude: Double,
    userLongitude: Double,
    office: OfficeLocation,
  ): GeofenceStatus {
    val distance = haversineDistanceMeters(
      startLat = userLatitude,
      startLng = userLongitude,
      endLat = office.latitude,
      endLng = office.longitude,
    )
    return GeofenceStatus(
      insideSchoolRadius = distance <= office.radiusMeters.toDouble(),
      distanceInMeters = distance,
      radiusLimitMeters = office.radiusMeters,
      locationName = office.name,
      latitude = userLatitude,
      longitude = userLongitude,
    )
  }

  companion object {
    private const val MEAN_EARTH_RADIUS_METERS = 6_371_000.0

    fun haversineDistanceMeters(
      startLat: Double,
      startLng: Double,
      endLat: Double,
      endLng: Double,
    ): Double {
      val deltaLat = Math.toRadians(endLat - startLat)
      val deltaLng = Math.toRadians(endLng - startLng)
      val sinHalfLat = sin(deltaLat * 0.5)
      val sinHalfLng = sin(deltaLng * 0.5)
      val h =
        sinHalfLat * sinHalfLat +
          cos(Math.toRadians(startLat)) * cos(Math.toRadians(endLat)) * sinHalfLng * sinHalfLng
      return 2.0 * MEAN_EARTH_RADIUS_METERS * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }

    fun formatMetersId(meters: Double): String {
      val localeId = Locale.forLanguageTag("id-ID")
      return if (meters >= 1000.0) {
        String.format(localeId, "%.2f km", meters / 1000.0)
      } else {
        String.format(localeId, "%.0f m", meters)
      }
    }
  }
}
