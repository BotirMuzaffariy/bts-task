package uz.muzaffariy.btstask.presentation.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitViewController
import org.koin.compose.koinInject
import uz.muzaffariy.btstask.bridge.MapViewFactory
import uz.muzaffariy.btstask.bridge.MarkerDragListener
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM

@Composable
actual fun YandexMap(
    state: MapState,
    onMarkerDragged: (MarkerId, DomainGeoPointM) -> Unit,
    modifier: Modifier,
) {
    val mapViewFactory = koinInject<MapViewFactory>()
    val currentOnMarkerDragged by rememberUpdatedState(onMarkerDragged)
    val handle =
        remember(mapViewFactory) {
            mapViewFactory.create(
                object : MarkerDragListener {
                    override fun onMarkerDragEnd(
                        markerId: MarkerId,
                        latitude: Double,
                        longitude: Double,
                    ) {
                        currentOnMarkerDragged(markerId, DomainGeoPointM(latitude, longitude))
                    }
                },
            )
        }

    DisposableEffect(handle) { onDispose { handle.dispose() } }
    LaunchedEffect(handle, state) { handle.render(state) }

    UIKitViewController(
        factory = { handle.viewController },
        modifier = modifier,
    )
}
