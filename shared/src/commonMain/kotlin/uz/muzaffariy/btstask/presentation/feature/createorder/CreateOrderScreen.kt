package uz.muzaffariy.btstask.presentation.feature.createorder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import uz.muzaffariy.btstask.domain.model.DomainRouteM
import uz.muzaffariy.btstask.presentation.designsystem.BtsCorners
import uz.muzaffariy.btstask.presentation.designsystem.BtsDimens
import uz.muzaffariy.btstask.presentation.designsystem.BtsSpacing
import uz.muzaffariy.btstask.presentation.designsystem.BtsTheme
import uz.muzaffariy.btstask.presentation.designsystem.component.BtsLocationDisabledView
import uz.muzaffariy.btstask.presentation.designsystem.component.BtsPermissionDeniedView
import uz.muzaffariy.btstask.presentation.feature.createorder.component.AddressField
import uz.muzaffariy.btstask.presentation.feature.createorder.component.CreateOrderTopBar
import uz.muzaffariy.btstask.presentation.map.MapState
import uz.muzaffariy.btstask.presentation.map.YandexMap
import uz.muzaffariy.btstask.presentation.mapper.distanceText
import uz.muzaffariy.btstask.presentation.model.LocationAccess
import uz.muzaffariy.btstask.resources.Res
import uz.muzaffariy.btstask.resources.common_retry
import uz.muzaffariy.btstask.resources.create_order_confirm
import uz.muzaffariy.btstask.resources.create_order_distance_label
import uz.muzaffariy.btstask.resources.create_order_dropoff_label
import uz.muzaffariy.btstask.resources.create_order_pickup_label

@Composable
internal fun CreateOrderScreen(
    state: CreateOrderState,
    snackbarHostState: SnackbarHostState,
    onIntent: (CreateOrderIntent) -> Unit,
) {
    // Insets: the top bar handles the status bar; the root scaffold already reserves the bottom bar.
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        topBar = { CreateOrderTopBar(onBack = { onIntent(CreateOrderIntent.BackClicked) }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        // The map keeps its size and only the panel follows the keyboard: resizing the native map view on
        // every keyboard frame makes it stutter and briefly shows an empty area under it.
        // The panel overlays the map, so its height is reported as a map inset to keep markers in view.
        val density = LocalDensity.current
        var panelHeightDp by remember { mutableStateOf<Float?>(null) }
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            MapArea(
                state = state,
                mapState = state.mapState.copy(bottomInsetDp = panelHeightDp),
                onIntent = onIntent,
                modifier = Modifier.fillMaxSize(),
            )
            FormPanel(
                state = state,
                onIntent = onIntent,
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .imePadding()
                        .onSizeChanged { panelHeightDp = it.height / density.density },
            )
        }
    }
}

@Composable
private fun MapArea(
    state: CreateOrderState,
    mapState: MapState,
    onIntent: (CreateOrderIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxWidth()) {
        YandexMap(
            state = mapState,
            onMarkerDragged = { markerId, point -> onIntent(CreateOrderIntent.MarkerDragged(markerId, point)) },
            modifier = Modifier.fillMaxSize(),
        )
        if (state.isLocationBlocked) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                // The form panel overlays the bottom of this area, so the message is centered above it.
                Box(modifier = Modifier.padding(bottom = (mapState.bottomInsetDp ?: 0f).dp)) {
                    LocationBlockedView(state.locationAccess, onIntent)
                }
            }
        }
    }
}

@Composable
private fun LocationBlockedView(
    locationAccess: LocationAccess,
    onIntent: (CreateOrderIntent) -> Unit,
) {
    if (locationAccess == LocationAccess.PermissionDenied) {
        BtsPermissionDeniedView(onOpenSettings = { onIntent(CreateOrderIntent.OpenSettingsClicked) })
    } else {
        BtsLocationDisabledView()
    }
}

@Composable
private fun FormPanel(
    state: CreateOrderState,
    onIntent: (CreateOrderIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = BtsCorners.Radius16, topEnd = BtsCorners.Radius16),
        shadowElevation = BtsDimens.PanelShadowElevation,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(BtsSpacing.Space16),
            verticalArrangement = Arrangement.spacedBy(BtsSpacing.Space12),
        ) {
            AddressField(
                label = stringResource(Res.string.create_order_pickup_label),
                field = state.pickup,
                onTextChange = { onIntent(CreateOrderIntent.AddressTextChanged(OrderPointField.Pickup, it)) },
            )
            AddressField(
                label = stringResource(Res.string.create_order_dropoff_label),
                field = state.dropoff,
                onTextChange = { onIntent(CreateOrderIntent.AddressTextChanged(OrderPointField.Dropoff, it)) },
            )
            RouteInfo(state = state, onRetry = { onIntent(CreateOrderIntent.RetryRouteClicked) })
            Button(
                onClick = { onIntent(CreateOrderIntent.ConfirmClicked) },
                enabled = !state.isSaving,
                shape = RoundedCornerShape(BtsCorners.Radius12),
                modifier = Modifier.fillMaxWidth().height(BtsDimens.ButtonHeight),
            ) {
                if (state.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(BtsDimens.SmallProgressSize),
                        strokeWidth = BtsDimens.SmallProgressStroke,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(stringResource(Res.string.create_order_confirm))
                }
            }
        }
    }
}

/** Distance of the built route, a loading indicator while it is built, or the failure with a retry. */
@Composable
private fun RouteInfo(
    state: CreateOrderState,
    onRetry: () -> Unit,
) {
    val routeMessage = state.routeMessage
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        when {
            state.isRouteLoading ->
                CircularProgressIndicator(
                    modifier = Modifier.size(BtsDimens.SmallProgressSize),
                    strokeWidth = BtsDimens.SmallProgressStroke,
                )
            routeMessage != null -> {
                Text(
                    text = stringResource(routeMessage.toStringResource()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onRetry) { Text(stringResource(Res.string.common_retry)) }
            }
            state.route != null -> {
                Text(
                    text = stringResource(Res.string.create_order_distance_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = distanceText(state.route.distanceMeters),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
    }
}

@Preview
@Composable
private fun CreateOrderScreenPreview() {
    BtsTheme {
        CreateOrderScreen(
            state =
                CreateOrderState(
                    locationAccess = LocationAccess.Available,
                    pickup = AddressFieldState(text = "Amir Temur ko'chasi, 12"),
                    route = DomainRouteM(emptyList(), distanceMeters = 2_400.0),
                ),
            snackbarHostState = SnackbarHostState(),
            onIntent = {},
        )
    }
}
