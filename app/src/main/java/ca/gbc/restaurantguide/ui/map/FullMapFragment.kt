package ca.gbc.restaurantguide.ui.map

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.location.Location
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import ca.gbc.restaurantguide.R
import ca.gbc.restaurantguide.model.Restaurant
import ca.gbc.restaurantguide.util.RESTAURANT_ZOOM
import ca.gbc.restaurantguide.util.RestaurantIntents
import ca.gbc.restaurantguide.util.toLatLng
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Full-screen Google Map with a marker on the restaurant. The my-location button asks for
 * location permission, then shows the user as a blue dot and the distance to the restaurant.
 */
class FullMapFragment : Fragment(R.layout.fragment_full_map) {

    private val viewModel: FullMapViewModel by viewModels { FullMapViewModel.Factory }
    private var current: Restaurant? = null

    /** Null until the map is ready, and again once the screen has no view. */
    private var googleMap: GoogleMap? = null
    /**
     * The camera is pointed at the restaurant once; after that the user moves it freely.
     * Stays false while there is nothing to point at (the position may still be on its way).
     */
    private var cameraPlaced = false
    /** Cancels location requests that are still running when the screen closes. */
    private var locationCancellation: CancellationTokenSource? = null

    private lateinit var infoCard: View
    private lateinit var noteText: TextView
    private lateinit var distanceText: TextView

    /** Asks for precise or approximate location; either one is enough to show a distance. */
    private val locationPermissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            when {
                results.values.any { it } -> showMyLocation()
                // Denied for good (second "Don't allow"): Android no longer asks, so the only
                // way to allow it is the app's page in Settings
                LOCATION_PERMISSIONS.none { shouldShowRequestPermissionRationale(it) } ->
                    showPermissionBlockedMessage()
                else -> showMessage(R.string.location_permission_needed)
            }
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        cameraPlaced = false
        locationCancellation = CancellationTokenSource()

        val nameText = view.findViewById<TextView>(R.id.text_name)
        val addressText = view.findViewById<TextView>(R.id.text_address)
        infoCard = view.findViewById(R.id.card_info)
        noteText = view.findViewById(R.id.text_map_note)
        distanceText = view.findViewById(R.id.text_distance)

        view.findViewById<FloatingActionButton>(R.id.fab_my_location).setOnClickListener {
            if (hasLocationPermission()) showMyLocation() else locationPermissionRequest.launch(LOCATION_PERMISSIONS)
        }
        view.findViewById<MaterialButton>(R.id.button_directions).setOnClickListener {
            current?.let { RestaurantIntents.directions(requireContext(), it) }
        }
        // The card grows once its texts are filled in, so the map padding has to follow it
        infoCard.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updateMapPadding() }

        val mapFragment = childFragmentManager.findFragmentById(R.id.map_fragment) as? SupportMapFragment
        mapFragment?.getMapAsync { map -> onMapReady(map) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.restaurant.collect { restaurant ->
                    current = restaurant
                    nameText.text = restaurant?.name.orEmpty()
                    addressText.text = restaurant?.address.orEmpty()
                    val notLocated = restaurant != null && restaurant.toLatLng() == null
                    noteText.visibility = if (notLocated) View.VISIBLE else View.GONE
                    updateDistance()
                    updateMap()
                }
            }
        }
    }

    private fun onMapReady(map: GoogleMap) {
        if (view == null) return // the screen closed before the map was ready
        googleMap = map
        map.uiSettings.isZoomControlsEnabled = true
        // We have our own my-location button (top right) instead of the map's built-in one
        map.uiSettings.isMyLocationButtonEnabled = false
        // After a rotation: show the blue dot again if the user had already asked for it
        if (viewModel.myLocation != null) showMyLocationDot(map)
        updateMapPadding()
        updateMap()
    }

    /** Draws the restaurant's marker and, the first time, points the camera at it. */
    private fun updateMap() {
        val map = googleMap ?: return
        val restaurant = current ?: return
        map.clear()
        restaurant.toLatLng()?.let { position ->
            map.addMarker(
                MarkerOptions().position(position).title(restaurant.name).snippet(restaurant.address)
            )
        }
        if (!cameraPlaced) cameraPlaced = moveCamera(map)
    }

    /**
     * Shows the restaurant, or the restaurant and the user together once the user is located.
     * Returns false if there is no position to show yet.
     */
    private fun moveCamera(map: GoogleMap): Boolean {
        val restaurant = current?.toLatLng()
        val me = viewModel.myLocation
        val center = restaurant ?: me ?: return false
        try {
            if (restaurant != null && me != null) {
                val bounds = LatLngBounds.builder().include(restaurant).include(me).build()
                val padding = (BOUNDS_PADDING_DP * resources.displayMetrics.density).roundToInt()
                map.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, padding))
            } else {
                map.moveCamera(CameraUpdateFactory.newLatLngZoom(center, RESTAURANT_ZOOM))
            }
        } catch (e: IllegalStateException) {
            // The map is not laid out yet, or is too small for the padding (small phone in landscape)
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(center, RESTAURANT_ZOOM))
        }
        return true
    }

    /** Shows the blue dot, finds the current position, then the distance to the restaurant. */
    private fun showMyLocation() {
        googleMap?.let { showMyLocationDot(it) }
        val cancellation = locationCancellation ?: return
        // GPS when precise location is allowed (the emulator only has GPS), else Wi-Fi / cell towers
        val priority = if (hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }
        try {
            LocationServices.getFusedLocationProviderClient(requireContext())
                .getCurrentLocation(priority, cancellation.token)
                .addOnSuccessListener { location ->
                    if (view == null) return@addOnSuccessListener
                    // null = no position could be found, usually because location is switched off
                    if (location == null) {
                        showMessage(R.string.turn_on_location)
                    } else {
                        onMyLocationFound(LatLng(location.latitude, location.longitude))
                    }
                }
                .addOnFailureListener { showMessage(R.string.turn_on_location) }
        } catch (e: SecurityException) {
            showMessage(R.string.location_permission_needed)
        }
    }

    private fun onMyLocationFound(me: LatLng) {
        viewModel.myLocation = me
        updateDistance()
        googleMap?.let { moveCamera(it) }
    }

    private fun showMyLocationDot(map: GoogleMap) {
        try {
            map.isMyLocationEnabled = true
        } catch (e: SecurityException) {
            // The permission was taken away: simply no blue dot
        }
    }

    private fun updateDistance() {
        val restaurant = current?.toLatLng()
        val me = viewModel.myLocation
        distanceText.text = when {
            restaurant == null -> getString(R.string.distance_unavailable)
            me == null -> getString(R.string.distance_placeholder)
            else -> formatDistance(me, restaurant)
        }
    }

    /** "Distance: 850 m" or "Distance: 2.4 km", in a straight line (not by road). */
    private fun formatDistance(from: LatLng, to: LatLng): String {
        val results = FloatArray(1)
        Location.distanceBetween(from.latitude, from.longitude, to.latitude, to.longitude, results)
        val meters = results[0]
        return if (meters < 1000) {
            getString(R.string.distance_m, meters.roundToInt())
        } else {
            getString(R.string.distance_km, meters / 1000)
        }
    }

    /** Keeps the zoom buttons, the Google logo and the camera's centre clear of the info card. */
    private fun updateMapPadding() {
        val map = googleMap ?: return
        val root = view ?: return
        if (resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            // layout-land puts the card in the bottom-left corner: keep the map clear of its side
            map.setPadding(infoCard.right, 0, 0, 0)
        } else {
            map.setPadding(0, 0, 0, root.height - infoCard.top)
        }
    }

    private fun hasLocationPermission(): Boolean =
        hasPermission(Manifest.permission.ACCESS_FINE_LOCATION) ||
            hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)

    private fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(requireContext(), permission) == PackageManager.PERMISSION_GRANTED

    /** Like [showMessage], with a button that opens this app's page in Settings. */
    private fun showPermissionBlockedMessage() {
        val root = view ?: return
        Snackbar.make(root, R.string.location_permission_blocked, Snackbar.LENGTH_LONG)
            .setAnchorView(infoCard)
            .setAction(R.string.settings) { context?.let { RestaurantIntents.appSettings(it) } }
            .show()
    }

    /** Snackbar shown just above the bottom card. */
    private fun showMessage(@StringRes message: Int) {
        val root = view ?: return
        Snackbar.make(root, message, Snackbar.LENGTH_LONG).setAnchorView(infoCard).show()
    }

    override fun onDestroyView() {
        locationCancellation?.cancel()
        locationCancellation = null
        googleMap = null
        super.onDestroyView()
    }

    companion object {
        private val LOCATION_PERMISSIONS = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )

        /** Space around the restaurant and the user when the camera shows both. */
        private const val BOUNDS_PADDING_DP = 64
    }
}
