package com.presensiku.app.core

/** Koordinat GPS (latitude dan longitude). */
data class LocationCoords(
    val latitude: Double,
    val longitude: Double,
)

/** Penyedia lokasi GPS perangkat. */
interface LocationProvider {
    suspend fun getCurrentLocation(): LocationCoords?
}
