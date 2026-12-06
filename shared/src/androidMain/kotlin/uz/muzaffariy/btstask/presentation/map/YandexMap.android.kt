package uz.muzaffariy.btstask.presentation.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.yandex.mapkit.MapKitFactory
import com.yandex.mapkit.mapview.MapView
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM

@Composable
actual fun YandexMap(
    state: MapState,
    onMarkerDragged: (MarkerId, DomainGeoPointM) -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnMarkerDragged by rememberUpdatedState(onMarkerDragged)
    val mapView = remember { MapView(context) }
    val renderer =
        remember(mapView) {
            MapStateRenderer(context, mapView) { id, point -> currentOnMarkerDragged(id, point) }
        }

    // Map objects live as long as the renderer. The lifecycle effect below restarts whenever the back stack
    // entry (and so the lifecycle owner) changes, e.g. when the tab is re-selected; disposing the renderer
    // there would remove the markers while this composition and its renderer stay alive.
    DisposableEffect(renderer) { onDispose { renderer.dispose() } }

    DisposableEffect(lifecycleOwner, mapView) {
        var isStarted = false
        val start = {
            if (!isStarted) {
                isStarted = true
                MapKitFactory.getInstance().onStart()
                mapView.onStart()
            }
        }
        val stop = {
            if (isStarted) {
                isStarted = false
                mapView.onStop()
                MapKitFactory.getInstance().onStop()
            }
        }
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> start()
                    Lifecycle.Event.ON_STOP -> stop()
                    else -> Unit
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            stop()
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { renderer.render(state) },
    )
}
