package ca.gbc.restaurantguide.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import ca.gbc.restaurantguide.R
import ca.gbc.restaurantguide.model.Restaurant
import java.util.Locale

/** Actions handled by other apps: phone dialer, Google Maps directions, email, sharing, Settings. */
object RestaurantIntents {

    fun dial(context: Context, phone: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(phone)))
        startSafely(context, intent)
    }

    /** Directions to the exact map position when it is known, otherwise to the address text. */
    fun directions(context: Context, restaurant: Restaurant) {
        val lat = restaurant.latitude
        val lng = restaurant.longitude
        // Ready to put in a URI either way. Locale.US keeps "." as the decimal separator.
        val destination = if (lat != null && lng != null) {
            String.format(Locale.US, "%.6f,%.6f", lat, lng)
        } else {
            Uri.encode(restaurant.address)
        }
        val mapsApp = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("google.navigation:q=$destination")
        ).setPackage("com.google.android.apps.maps")
        try {
            context.startActivity(mapsApp)
        } catch (e: ActivityNotFoundException) {
            // Google Maps app not installed: open directions in the browser instead
            val web = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$destination")
            )
            startSafely(context, web)
        }
    }

    /**
     * Google Maps link for the restaurant: exact coordinates when the address was located,
     * otherwise a search for the address text. Opens in any browser or the Maps app.
     */
    fun mapsLink(restaurant: Restaurant): String {
        val lat = restaurant.latitude
        val lng = restaurant.longitude
        val query = if (lat != null && lng != null) {
            String.format(Locale.US, "%.6f,%.6f", lat, lng)
        } else {
            Uri.encode(restaurant.address)
        }
        return "https://www.google.com/maps/search/?api=1&query=$query"
    }

    /** The text shared by every option: name, rating, address, phones, tags, description, map link. */
    fun shareText(context: Context, restaurant: Restaurant): String = buildString {
        appendLine(restaurant.name)
        appendLine(context.getString(R.string.share_rating, restaurant.rating))
        appendLine(restaurant.address)
        if (restaurant.phones.isNotEmpty()) {
            appendLine(context.getString(R.string.share_phones, restaurant.phones.joinToString(", ")))
        }
        if (restaurant.tags.isNotEmpty()) {
            appendLine(context.getString(R.string.share_tags, restaurant.tags.joinToString(" · ")))
        }
        if (restaurant.description.isNotBlank()) appendLine().appendLine(restaurant.description)
        appendLine()
        append(context.getString(R.string.share_map, mapsLink(restaurant)))
    }

    /**
     * Opens an email app (ACTION_SENDTO with "mailto:" only matches email apps) with the
     * subject and the restaurant details already filled in. The user picks the recipient.
     */
    fun email(context: Context, restaurant: Restaurant) {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_subject, restaurant.name))
            putExtra(Intent.EXTRA_TEXT, shareText(context, restaurant))
        }
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, R.string.no_email_app, Toast.LENGTH_SHORT).show()
        }
    }

    /** "More apps…": the normal Android share sheet (Messages, WhatsApp, Drive, ...). */
    fun share(context: Context, restaurant: Restaurant) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_subject, restaurant.name))
            putExtra(Intent.EXTRA_TEXT, shareText(context, restaurant))
        }
        startSafely(context, Intent.createChooser(send, context.getString(R.string.share_with)))
    }

    /**
     * Shares straight to the Facebook app. Facebook only accepts a link, so we share the
     * map link. Without the app installed, Facebook's web share page opens instead.
     */
    fun shareToFacebook(context: Context, restaurant: Restaurant) {
        val link = mapsLink(restaurant)
        shareToApp(
            context,
            packageName = FACEBOOK_PACKAGE,
            text = link,
            webFallback = "https://www.facebook.com/sharer/sharer.php?u=" + Uri.encode(link)
        )
    }

    /** Shares straight to the X (Twitter) app, or to X's web "post" page if it is not installed. */
    fun shareToX(context: Context, restaurant: Restaurant) {
        val text = context.getString(
            R.string.share_x_text,
            restaurant.name,
            restaurant.rating,
            mapsLink(restaurant)
        )
        shareToApp(
            context,
            packageName = X_PACKAGE,
            text = text,
            webFallback = "https://twitter.com/intent/tweet?text=" + Uri.encode(text)
        )
    }

    private fun shareToApp(context: Context, packageName: String, text: String, webFallback: String) {
        val app = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            setPackage(packageName)
        }
        try {
            context.startActivity(app)
        } catch (e: ActivityNotFoundException) {
            startSafely(context, Intent(Intent.ACTION_VIEW, Uri.parse(webFallback)))
        }
    }

    /** This app's page in the system Settings (where a permission denied for good can be allowed). */
    fun appSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        )
        startSafely(context, intent)
    }

    private fun startSafely(context: Context, intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, R.string.no_app_found, Toast.LENGTH_SHORT).show()
        }
    }

    private const val FACEBOOK_PACKAGE = "com.facebook.katana"
    private const val X_PACKAGE = "com.twitter.android"
}
