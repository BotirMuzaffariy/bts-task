package uz.muzaffariy.btstask.domain.service

/** Synchronous snapshot of what the device currently allows for location access. */
interface LocationAvailability {
    fun permissionStatus(): LocationPermissionStatus

    /** Whether the system location switch (GPS / location services) is on. */
    fun isLocationServiceEnabled(): Boolean
}

/** State of the location permission; [NotDetermined] means it was never requested. */
enum class LocationPermissionStatus {
    Granted,
    Denied,
    NotDetermined,
}
