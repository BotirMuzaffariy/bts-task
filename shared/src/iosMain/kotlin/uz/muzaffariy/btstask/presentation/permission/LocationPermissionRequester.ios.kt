package uz.muzaffariy.btstask.presentation.permission

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.darwin.NSObject
import uz.muzaffariy.btstask.domain.service.LocationPermissionStatus
import uz.muzaffariy.btstask.permission.toPermissionStatus

@Composable
actual fun rememberLocationPermissionRequester(onResult: (LocationPermissionStatus) -> Unit): () -> Unit {
    val currentOnResult = rememberUpdatedState(onResult)
    // The remembered requester owns manager and delegate, which keeps the weak delegate alive.
    val requester = remember { AuthorizationRequester { currentOnResult.value(it) } }
    return requester::request
}

private class AuthorizationRequester(
    private val onResult: (LocationPermissionStatus) -> Unit,
) : NSObject(),
    CLLocationManagerDelegateProtocol {
    private val manager = CLLocationManager()
    private var isAwaitingResult = false

    init {
        manager.delegate = this
    }

    fun request() {
        val status = manager.authorizationStatus.toPermissionStatus()
        if (status != LocationPermissionStatus.NotDetermined) {
            onResult(status)
            return
        }
        isAwaitingResult = true
        manager.requestWhenInUseAuthorization()
    }

    // CoreLocation also calls this when the delegate is assigned, hence the isAwaitingResult guard.
    override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
        if (!isAwaitingResult) return
        val status = manager.authorizationStatus.toPermissionStatus()
        if (status == LocationPermissionStatus.NotDetermined) return
        isAwaitingResult = false
        onResult(status)
    }
}
