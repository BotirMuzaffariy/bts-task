package uz.muzaffariy.btstask.presentation.model

/** What the screen may do with the device location right now. */
internal enum class LocationAccess {
    Checking,
    PermissionDenied,
    LocationDisabled,
    Available,
}
