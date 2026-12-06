package uz.muzaffariy.btstask.fake

import uz.muzaffariy.btstask.domain.service.LocationAvailability
import uz.muzaffariy.btstask.domain.service.LocationPermissionStatus

/** Permission status and the system location switch are plain mutable properties. */
class FakeLocationAvailability(
    var status: LocationPermissionStatus = LocationPermissionStatus.Granted,
    var isServiceEnabled: Boolean = true,
) : LocationAvailability {
    override fun permissionStatus(): LocationPermissionStatus = status

    override fun isLocationServiceEnabled(): Boolean = isServiceEnabled
}
