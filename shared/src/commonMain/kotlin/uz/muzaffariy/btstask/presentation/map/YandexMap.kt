package uz.muzaffariy.btstask.presentation.map

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM

/**
 * Yandex map driven by [state]. [onMarkerDragged] reports the final position once a drag ends.
 * The platform actual owns the native map view and ties it to the host lifecycle.
 */
@Composable
expect fun YandexMap(
    state: MapState,
    onMarkerDragged: (MarkerId, DomainGeoPointM) -> Unit,
    modifier: Modifier = Modifier,
)
