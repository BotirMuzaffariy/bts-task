package uz.muzaffariy.btstask.location

import android.annotation.SuppressLint
import android.content.Context
import android.os.Looper
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.service.LocationTracker

private const val UPDATE_INTERVAL_MILLIS = 2_000L

/**
 * [LocationTracker] backed by the fused location provider.
 *
 * Emits the last known fix first for a quick initial position. A missing permission surfaces as a
 * [SecurityException] that closes the flow, so callers must check permission before collecting.
 */
internal class FusedLocationTracker(
    context: Context,
) : LocationTracker {
    private val client = LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission") // SecurityException is caught and forwarded to the collector.
    override fun observeLocation(): Flow<DomainGeoPointM> =
        callbackFlow {
            var hasFreshLocation = false
            val callback =
                object : LocationCallback() {
                    override fun onLocationResult(result: LocationResult) {
                        result.lastLocation?.let {
                            hasFreshLocation = true
                            trySend(DomainGeoPointM(it.latitude, it.longitude))
                        }
                    }
                }
            val request =
                LocationRequest
                    .Builder(Priority.PRIORITY_HIGH_ACCURACY, UPDATE_INTERVAL_MILLIS)
                    .build()
            try {
                // The cached fix only speeds up the first frame; it must not overwrite a fresher update.
                client.lastLocation.addOnSuccessListener { location ->
                    if (!hasFreshLocation) location?.let { trySend(DomainGeoPointM(it.latitude, it.longitude)) }
                }
                client.requestLocationUpdates(request, callback, Looper.getMainLooper())
            } catch (securityException: SecurityException) {
                close(securityException)
            }
            awaitClose { client.removeLocationUpdates(callback) }
        }
}
