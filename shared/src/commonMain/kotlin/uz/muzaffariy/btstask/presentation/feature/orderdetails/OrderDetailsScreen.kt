package uz.muzaffariy.btstask.presentation.feature.orderdetails

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.stringResource
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.presentation.designsystem.BtsSpacing
import uz.muzaffariy.btstask.presentation.designsystem.BtsTheme
import uz.muzaffariy.btstask.presentation.designsystem.component.BtsLoadingView
import uz.muzaffariy.btstask.presentation.designsystem.component.BtsMessageView
import uz.muzaffariy.btstask.presentation.feature.orderdetails.component.LocationBanner
import uz.muzaffariy.btstask.presentation.feature.orderdetails.component.OrderDetailsPanel
import uz.muzaffariy.btstask.presentation.feature.orderdetails.component.OrderDetailsTopBar
import uz.muzaffariy.btstask.presentation.map.YandexMap
import uz.muzaffariy.btstask.presentation.model.LocationAccess
import uz.muzaffariy.btstask.presentation.model.UiAddressM
import uz.muzaffariy.btstask.presentation.model.UiOrderM
import uz.muzaffariy.btstask.resources.Res
import uz.muzaffariy.btstask.resources.common_back
import uz.muzaffariy.btstask.resources.order_details_not_found

@Composable
internal fun OrderDetailsScreen(
    state: OrderDetailsState,
    onIntent: (OrderDetailsIntent) -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            OrderDetailsTopBar(
                numberText = state.order?.numberText,
                onBack = { onIntent(OrderDetailsIntent.BackClicked) },
            )
        },
    ) { innerPadding ->
        val order = state.order
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when {
                order != null -> OrderContent(state = state, order = order, onIntent = onIntent)
                state.isNotFound ->
                    BtsMessageView(
                        title = stringResource(Res.string.order_details_not_found),
                        actionLabel = stringResource(Res.string.common_back),
                        onAction = { onIntent(OrderDetailsIntent.BackClicked) },
                    )
                else -> BtsLoadingView()
            }
        }
    }
}

@Composable
private fun OrderContent(
    state: OrderDetailsState,
    order: UiOrderM,
    onIntent: (OrderDetailsIntent) -> Unit,
) {
    // The panel and the banner overlay the map, so their heights are map insets that keep both points in view.
    val density = LocalDensity.current
    var panelHeightDp by remember { mutableStateOf<Float?>(null) }
    var bannerHeightDp by remember { mutableFloatStateOf(0f) }
    Box(modifier = Modifier.fillMaxSize()) {
        YandexMap(
            state =
                state.mapState.copy(
                    bottomInsetDp = panelHeightDp,
                    topInsetDp = if (state.isLocationBlocked) bannerHeightDp else 0f,
                ),
            onMarkerDragged = { _, _ -> },
            modifier = Modifier.fillMaxSize(),
        )
        if (state.isLocationBlocked) {
            LocationBanner(
                isPermissionDenied = state.locationAccess == LocationAccess.PermissionDenied,
                onOpenSettings = { onIntent(OrderDetailsIntent.OpenSettingsClicked) },
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .onSizeChanged { bannerHeightDp = it.height / density.density }
                        .padding(BtsSpacing.Space12),
            )
        }
        OrderDetailsPanel(
            order = order,
            isRouteLoading = state.isRouteLoading,
            routeMessage = state.routeMessage,
            onRetryRoute = { onIntent(OrderDetailsIntent.RetryRouteClicked) },
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .onSizeChanged { panelHeightDp = it.height / density.density },
        )
    }
}

private val previewPoint = DomainGeoPointM(41.31, 69.28)

@Preview
@Composable
private fun OrderDetailsScreenPreview() {
    BtsTheme {
        OrderDetailsScreen(
            state =
                OrderDetailsState(
                    isLoading = false,
                    order =
                        UiOrderM(
                            id = 1L,
                            number = "F12005",
                            distanceMeters = 2_400.0,
                            pickup = UiAddressM("Amir Temur ko'chasi, 12", "Toshkent", previewPoint),
                            dropoff = UiAddressM("Navoiy ko'chasi, 5", "Toshkent", previewPoint),
                        ),
                    locationAccess = LocationAccess.PermissionDenied,
                ),
            onIntent = {},
        )
    }
}
