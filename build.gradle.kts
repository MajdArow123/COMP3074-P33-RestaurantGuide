// Top-level build file
plugins {
    id("com.android.application") version "8.5.2" apply false
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false
    // KSP runs Room's code generator (must match the Kotlin version above)
    id("com.google.devtools.ksp") version "1.9.24-1.0.20" apply false
    // Reads MAPS_API_KEY from local.properties, so the Google Maps key is never committed
    id("com.google.android.libraries.mapsplatform.secrets-gradle-plugin") version "2.0.1" apply false
}
