package uz.muzaffariy.btstask.presentation.feature.orderdetails

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.muzaffariy.btstask.core.base.CollectEvents
import uz.muzaffariy.btstask.presentation.permission.rememberAppSettingsOpener
import uz.muzaffariy.btstask.presentation.permission.rememberLocationPermissionRequester

/**
 * Wires [OrderDetailsViewModel] to [OrderDetailsScreen]: platform permission dialog and settings page, and
 * the start/stop of live tracking with the screen lifecycle.
 */
@Composable
internal fun OrderDetailsRoute(
    onNavigateBack: () -> Unit,
    viewModel: OrderDetailsViewModel,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val requestPermission =
        rememberLocationPermissionRequester { status ->
            viewModel.onIntent(OrderDetailsIntent.LocationPermissionResult(status))
        }
    val openAppSettings = rememberAppSettingsOpener()

    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onIntent(OrderDetailsIntent.ScreenStarted) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onIntent(OrderDetailsIntent.ScreenStopped) }
    CollectEvents(viewModel.events) { event ->
        when (event) {
            OrderDetailsEvent.RequestLocationPermission -> requestPermission()
            OrderDetailsEvent.OpenAppSettings -> openAppSettings()
            OrderDetailsEvent.NavigateBack -> onNavigateBack()
        }
    }
    OrderDetailsScreen(state = state, onIntent = viewModel::onIntent)
}
