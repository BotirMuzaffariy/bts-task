package uz.muzaffariy.btstask.presentation.permission

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import uz.muzaffariy.btstask.domain.service.LocationPermissionStatus
import uz.muzaffariy.btstask.permission.LocationPermissionRequestFlag

private val locationPermissions =
    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

@Composable
actual fun rememberLocationPermissionRequester(onResult: (LocationPermissionStatus) -> Unit): () -> Unit {
    val context = LocalContext.current
    val requestFlag = remember(context) { LocationPermissionRequestFlag(context) }
    val currentOnResult by rememberUpdatedState(onResult)
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            requestFlag.wasRequested = true
            val isGranted = results.values.any { it }
            currentOnResult(if (isGranted) LocationPermissionStatus.Granted else LocationPermissionStatus.Denied)
        }
    return remember(launcher) { { launcher.launch(locationPermissions) } }
}
