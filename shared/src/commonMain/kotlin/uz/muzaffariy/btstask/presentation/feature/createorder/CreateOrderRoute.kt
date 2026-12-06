package uz.muzaffariy.btstask.presentation.feature.createorder

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.koin.compose.viewmodel.koinViewModel
import uz.muzaffariy.btstask.core.base.CollectEvents
import uz.muzaffariy.btstask.presentation.permission.rememberAppSettingsOpener
import uz.muzaffariy.btstask.presentation.permission.rememberLocationPermissionRequester

/**
 * Wires [CreateOrderViewModel] to [CreateOrderScreen]: launches the platform permission dialog and
 * settings page, shows messages and reports lifecycle resumes.
 */
@Composable
internal fun CreateOrderRoute(
    onNavigateToOrderList: () -> Unit,
    viewModel: CreateOrderViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val requestPermission =
        rememberLocationPermissionRequester { status ->
            viewModel.onIntent(CreateOrderIntent.LocationPermissionResult(status))
        }
    val openAppSettings = rememberAppSettingsOpener()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onIntent(CreateOrderIntent.ScreenResumed) }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.onIntent(CreateOrderIntent.ScreenPaused) }
    CollectEvents(viewModel.events) { event ->
        when (event) {
            CreateOrderEvent.RequestLocationPermission -> requestPermission()
            CreateOrderEvent.OpenAppSettings -> openAppSettings()
            CreateOrderEvent.NavigateToOrderList, CreateOrderEvent.OrderCreated -> onNavigateToOrderList()
            is CreateOrderEvent.ShowMessage -> {
                val text = getString(event.message.toStringResource())
                // Launched separately so a visible snackbar does not hold back later events.
                scope.launch { snackbarHostState.showSnackbar(text) }
            }
        }
    }
    CreateOrderScreen(state = state, snackbarHostState = snackbarHostState, onIntent = viewModel::onIntent)
}
