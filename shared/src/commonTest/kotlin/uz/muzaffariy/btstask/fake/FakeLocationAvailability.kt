package uz.muzaffariy.btstask.fake

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import uz.muzaffariy.btstask.domain.service.LocationAvailability
import uz.muzaffariy.btstask.domain.service.LocationPermissionStatus

/** Permission status is a plain property; the system location switch is a flow so tests can toggle it live. */
class FakeLocationAvailability(
    var status: LocationPermissionStatus = LocationPermissionStatus.Granted,
    isServiceEnabled: Boolean = true,
) : LocationAvailability {
    private val serviceEnabled = MutableStateFlow(isServiceEnabled)

    var isServiceEnabled: Boolean
        get() = serviceEnabled.value
        set(value) {
            serviceEnabled.value = value
        }

    override fun permissionStatus(): LocationPermissionStatus = status

    override fun isLocationServiceEnabled(): Boolean = serviceEnabled.value

    override fun observeLocationServiceEnabled(): Flow<Boolean> = serviceEnabled
}
