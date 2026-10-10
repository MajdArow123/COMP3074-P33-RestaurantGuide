package ca.gbc.restaurantguide.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import ca.gbc.restaurantguide.R
import ca.gbc.restaurantguide.model.Restaurant

/** Actions handled by other apps: phone dialer, Google Maps directions, share sheet. */
object RestaurantIntents {

    fun dial(context: Context, phone: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(phone)))
        startSafely(context, intent)
    }

    fun directions(context: Context, address: String) {
        val mapsApp = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("google.navigation:q=" + Uri.encode(address))
        ).setPackage("com.google.android.apps.maps")
        try {
            context.startActivity(mapsApp)
        } catch (e: ActivityNotFoundException) {
            // Google Maps app not installed: open directions in the browser instead
            val web = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/maps/dir/?api=1&destination=" + Uri.encode(address))
            )
            startSafely(context, web)
        }
    }

    fun share(context: Context, restaurant: Restaurant) {
        val text = buildString {
            appendLine(restaurant.name)
            appendLine(context.getString(R.string.share_rating, restaurant.rating))
            appendLine(restaurant.address)
            if (restaurant.phones.isNotEmpty()) appendLine(restaurant.phones.joinToString(", "))
            if (restaurant.tags.isNotEmpty()) appendLine(restaurant.tags.joinToString(" · "))
            if (restaurant.description.isNotBlank()) appendLine().appendLine(restaurant.description)
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_subject, restaurant.name))
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startSafely(context, Intent.createChooser(send, context.getString(R.string.share_with)))
    }

    private fun startSafely(context: Context, intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, R.string.no_app_found, Toast.LENGTH_SHORT).show()
        }
    }
}
