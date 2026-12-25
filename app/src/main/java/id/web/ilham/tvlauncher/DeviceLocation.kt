package id.web.ilham.tvlauncher

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/** The system's own location, as a city. Null when the device cannot provide one. Needs the location permission. */
object DeviceLocation {
    @SuppressLint("MissingPermission")
    suspend fun city(context: Context, fallbackName: String): City? {
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        val providers = runCatching { manager.getProviders(true) }.getOrDefault(emptyList())
        var location: Location? = providers.firstNotNullOfOrNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
        if (location == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            for (provider in providers.filter { it != LocationManager.PASSIVE_PROVIDER }) {
                location = withTimeoutOrNull(10_000L) {
                    suspendCancellableCoroutine { result ->
                        val cancel = CancellationSignal()
                        result.invokeOnCancellation { cancel.cancel() }
                        manager.getCurrentLocation(provider, cancel, context.mainExecutor) { result.resume(it) }
                    }
                }
                if (location != null) break
            }
        }
        val found = location ?: return null
        return withContext(Dispatchers.IO) {
            @Suppress("DEPRECATION")
            val name = runCatching {
                Geocoder(context, Locale.getDefault()).getFromLocation(found.latitude, found.longitude, 1)
                    ?.firstOrNull()?.let { it.subAdminArea ?: it.locality ?: it.adminArea }
            }.getOrNull()
            val elevation = if (found.hasAltitude()) found.altitude else OpenMeteo.elevation(found.latitude, found.longitude)
            City(name ?: fallbackName, found.latitude, found.longitude, elevation)
        }
    }
}
