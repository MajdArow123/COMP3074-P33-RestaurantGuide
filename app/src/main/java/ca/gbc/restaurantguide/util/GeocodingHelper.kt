package ca.gbc.restaurantguide.util

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** What the Geocoder found for an address. */
data class GeocodeResult(
    /** The full, tidy address, for example "88 College St, Toronto, ON M5G 1L4, Canada". */
    val formattedAddress: String,
    val latitude: Double,
    val longitude: Double
)

/**
 * Turns a typed address into a formatted address plus map coordinates, using Android's
 * built-in Geocoder. It needs an internet connection, but no API key.
 * It never throws: no internet, an unknown address or a missing Geocoder all return null.
 */
object GeocodingHelper {

    private const val TAG = "GeocodingHelper"
    private const val TIMEOUT_MS = 10_000L

    suspend fun geocode(context: Context, address: String): GeocodeResult? {
        val typed = address.trim()
        if (typed.isEmpty() || !Geocoder.isPresent()) return null
        val geocoder = Geocoder(context.applicationContext)
        return try {
            val match = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                findWithListener(geocoder, typed)
            } else {
                findBlocking(geocoder, typed)
            }
            match?.let { toResult(it, typed) }
        } catch (e: CancellationException) {
            throw e // the screen closed: not a failure
        } catch (e: Exception) {
            // Usually IOException (no internet / service not available) or IllegalArgumentException
            Log.w(TAG, "Could not geocode the address", e)
            null
        }
    }

    /** Android 13+: the Geocoder answers in a callback, which we turn into a suspend call. */
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private suspend fun findWithListener(geocoder: Geocoder, address: String): Address? =
        withTimeoutOrNull(TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                geocoder.getFromLocationName(address, 1, object : Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: MutableList<Address>) {
                        if (continuation.isActive) continuation.resume(addresses.firstOrNull())
                    }

                    override fun onError(errorMessage: String?) {
                        if (continuation.isActive) continuation.resume(null)
                    }
                })
            }
        }

    /** Android 8–12: the old call blocks until the answer arrives, so it runs on a background thread. */
    @Suppress("DEPRECATION") // replaced by the listener version on Android 13+
    private suspend fun findBlocking(geocoder: Geocoder, address: String): Address? =
        withContext(Dispatchers.IO) {
            geocoder.getFromLocationName(address, 1)?.firstOrNull()
        }

    /** Returns null if the match has no coordinates (reading them would throw). */
    private fun toResult(match: Address, typed: String): GeocodeResult? {
        if (!match.hasLatitude() || !match.hasLongitude()) return null
        val line = if (match.maxAddressLineIndex >= 0) match.getAddressLine(0) else null
        return GeocodeResult(
            formattedAddress = if (line.isNullOrBlank()) typed else line.trim(),
            latitude = match.latitude,
            longitude = match.longitude
        )
    }
}
