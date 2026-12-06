package uz.muzaffariy.btstask.permission

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import uz.muzaffariy.btstask.domain.service.LocationAvailability
import uz.muzaffariy.btstask.domain.service.LocationPermissionStatus

/** Approximate (coarse) location counts as granted. */
internal class AndroidLocationAvailability(
    private val context: Context,
) : LocationAvailability {
    private val requestFlag = LocationPermissionRequestFlag(context)

    override fun permissionStatus(): LocationPermissionStatus =
        when {
            context.isGranted(Manifest.permission.ACCESS_FINE_LOCATION) ||
                context.isGranted(Manifest.permission.ACCESS_COARSE_LOCATION) -> LocationPermissionStatus.Granted
            requestFlag.wasRequested -> LocationPermissionStatus.Denied
            else -> LocationPermissionStatus.NotDetermined
        }

    override fun isLocationServiceEnabled(): Boolean {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        return locationManager != null && LocationManagerCompat.isLocationEnabled(locationManager)
    }

    override fun observeLocationServiceEnabled(): Flow<Boolean> =
        callbackFlow {
            val receiver =
                object : BroadcastReceiver() {
                    override fun onReceive(
                        context: Context,
                        intent: Intent,
                    ) {
                        trySend(isLocationServiceEnabled())
                    }
                }
            ContextCompat.registerReceiver(
                context,
                receiver,
                IntentFilter(LocationManager.PROVIDERS_CHANGED_ACTION),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            trySend(isLocationServiceEnabled())
            awaitClose { context.unregisterReceiver(receiver) }
        }.distinctUntilChanged()

    private fun Context.isGranted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
}
