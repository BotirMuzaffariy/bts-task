package uz.muzaffariy.btstask.permission

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import platform.CoreLocation.CLAuthorizationStatus
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import uz.muzaffariy.btstask.domain.service.LocationAvailability
import uz.muzaffariy.btstask.domain.service.LocationPermissionStatus

internal class IosLocationAvailability : LocationAvailability {
    override fun permissionStatus(): LocationPermissionStatus =
        CLLocationManager().authorizationStatus.toPermissionStatus()

    override fun isLocationServiceEnabled(): Boolean = CLLocationManager.locationServicesEnabled()

    /**
     * Location services can only be toggled in the Settings app, which backgrounds this one; the screen
     * stop/start recheck already covers it, so a single snapshot is enough.
     */
    override fun observeLocationServiceEnabled(): Flow<Boolean> = flow { emit(isLocationServiceEnabled()) }
}

/** Restricted and denied both mean the user cannot grant access from within the app. */
@OptIn(ExperimentalForeignApi::class)
internal fun CLAuthorizationStatus.toPermissionStatus(): LocationPermissionStatus =
    when (this) {
        kCLAuthorizationStatusAuthorizedWhenInUse,
        kCLAuthorizationStatusAuthorizedAlways,
        -> LocationPermissionStatus.Granted
        kCLAuthorizationStatusNotDetermined -> LocationPermissionStatus.NotDetermined
        else -> LocationPermissionStatus.Denied
    }
