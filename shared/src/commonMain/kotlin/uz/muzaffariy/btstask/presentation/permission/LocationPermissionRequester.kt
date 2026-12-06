package uz.muzaffariy.btstask.presentation.permission

import androidx.compose.runtime.Composable
import uz.muzaffariy.btstask.domain.service.LocationPermissionStatus

/**
 * Returns a function that shows the system location permission request and reports the resulting
 * status through [onResult]. If the permission was already decided, the current status is reported.
 */
@Composable
expect fun rememberLocationPermissionRequester(onResult: (LocationPermissionStatus) -> Unit): () -> Unit
