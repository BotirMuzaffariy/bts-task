package uz.muzaffariy.btstask.bridge

import platform.UIKit.UIViewController
import uz.muzaffariy.btstask.presentation.map.MapState
import uz.muzaffariy.btstask.presentation.map.MarkerId

/** Receives the final position of a dragged marker. */
interface MarkerDragListener {
    fun onMarkerDragEnd(
        markerId: MarkerId,
        latitude: Double,
        longitude: Double,
    )
}

/** One live Swift map; the Compose side embeds [viewController] and pushes [render] updates. */
interface MapViewHandle {
    val viewController: UIViewController

    /** Applies [state]; Swift keeps the latest state if the map is not loaded yet. */
    fun render(state: MapState)

    /** Releases listeners and map objects; called when the composable leaves composition. */
    fun dispose()
}

/** Implemented in Swift; creates a `YMKMapView`-owning controller per map composable. */
interface MapViewFactory {
    fun create(dragListener: MarkerDragListener): MapViewHandle
}
