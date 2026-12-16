package io.github.saddexrnx.radardz.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import io.github.saddexrnx.radardz.core.LatLng
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/** The phone's own position. It stays on the phone: nothing here is sent anywhere. */
class Locator(private val context: Context) {
    private val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    /** Call only after the user has allowed location. Null means it's switched off or not found. */
    @SuppressLint("MissingPermission")
    suspend fun current(): LatLng? {
        val wanted = buildList {
            if (Build.VERSION.SDK_INT >= 31) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
        }
        for (provider in wanted) {
            val ready = runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false)
            if (!ready) continue
            val found = withTimeoutOrNull(12_000) { ask(provider) } ?: continue
            return LatLng(found.latitude, found.longitude)
        }
        return null
    }

    @SuppressLint("MissingPermission")
    private suspend fun ask(provider: String): Location? = suspendCancellableCoroutine { next ->
        val signal = CancellationSignal()
        next.invokeOnCancellation { signal.cancel() }
        try {
            LocationManagerCompat.getCurrentLocation(
                manager, provider, signal, ContextCompat.getMainExecutor(context),
            ) { location: Location? -> if (next.isActive) next.resume(location) }
        } catch (_: SecurityException) {
            if (next.isActive) next.resume(null)
        }
    }
}
