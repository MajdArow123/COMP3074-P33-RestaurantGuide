package ca.gbc.restaurantguide.util

import ca.gbc.restaurantguide.model.Restaurant
import com.google.android.gms.maps.model.LatLng

/** Camera zoom used to show one restaurant (15 = a few streets around it). */
const val RESTAURANT_ZOOM = 15f

/** The restaurant's position for Google Maps, or null while its address has not been located. */
fun Restaurant.toLatLng(): LatLng? {
    val lat = latitude ?: return null
    val lng = longitude ?: return null
    return LatLng(lat, lng)
}
