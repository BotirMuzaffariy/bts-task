package uz.muzaffariy.btstask.presentation.map

import com.yandex.mapkit.Animation
import com.yandex.mapkit.ScreenPoint
import com.yandex.mapkit.ScreenRect
import com.yandex.mapkit.geometry.BoundingBox
import com.yandex.mapkit.geometry.Geometry
import com.yandex.mapkit.geometry.Point
import com.yandex.mapkit.map.CameraListener
import com.yandex.mapkit.map.CameraPosition
import com.yandex.mapkit.map.CameraUpdateReason
import com.yandex.mapkit.map.SizeChangedListener
import com.yandex.mapkit.mapview.MapView
import java.lang.ref.WeakReference

private const val FIT_PADDING_DP = 64f
private const val CAMERA_ANIMATION_SECONDS = 0.4f
private const val DEFAULT_ZOOM = 15f

/**
 * Keeps the camera of one [MapView] in the map area not covered by overlays: applies each camera request
 * once per id, waits until the view size and the overlay heights are known, and re-fits the last request
 * when that area changes, until the user moves the map.
 */
internal class MapCameraController(
    private val mapView: MapView,
    private val density: Float,
) {
    private val map = mapView.mapWindow.map
    private var lastCameraRequestId: Long? = null
    private var topInsetPx = 0f
    private var bottomInsetPx = 0f
    private var isInsetKnown = false

    /** Camera request waiting for the map to get a usable size and the overlay to be measured. */
    private var pendingCamera: MapCameraRequest? = null

    /** Last applied camera request; re-applied when the free map area changes, until the user moves the map. */
    private var lastAppliedCamera: MapCameraRequest? = null
    private var isCameraMovedByUser = false

    // MapKit keeps size listeners weakly; the focus rect depends on the view size, which arrives after layout.
    private val sizeListener =
        SizeChangedListener { _, _, _ ->
            applyFocusRect()
            pendingCamera?.let(::moveCamera) ?: refitIfUntouched()
        }

    private val cameraListener =
        CameraListener { _, _, reason, _ ->
            if (reason == CameraUpdateReason.GESTURES) isCameraMovedByUser = true
        }

    // The same reference must be passed to add and remove: WeakReference equality is identity.
    private val sizeListenerReference = WeakReference(sizeListener)
    private val cameraListenerReference = WeakReference(cameraListener)

    init {
        mapView.mapWindow.addSizeChangedListener(sizeListenerReference)
        map.addCameraListener(cameraListenerReference)
    }

    fun update(state: MapState) {
        val newTopInsetPx = state.topInsetDp * density
        val newBottomInsetPx = (state.bottomInsetDp ?: 0f) * density
        val isFreeAreaChanged = newTopInsetPx != topInsetPx || newBottomInsetPx != bottomInsetPx
        topInsetPx = newTopInsetPx
        bottomInsetPx = newBottomInsetPx
        isInsetKnown = state.bottomInsetDp != null
        applyFocusRect()
        state.camera?.let(::applyCameraOnce)
        when {
            isInsetKnown && pendingCamera != null -> mapView.post { pendingCamera?.let(::moveCamera) }
            isFreeAreaChanged -> mapView.post(::refitIfUntouched)
        }
    }

    fun dispose() {
        mapView.mapWindow.removeSizeChangedListener(sizeListenerReference)
        map.removeCameraListener(cameraListenerReference)
        pendingCamera = null
        lastAppliedCamera = null
    }

    /** Restricts the map's "visible area" to the part not covered by overlays so camera moves center there. */
    private fun applyFocusRect() {
        val width = mapView.mapWindow.width()
        val height = mapView.mapWindow.height()
        if (width <= 0 || height <= 0) return
        val visibleBottom = (height - bottomInsetPx).coerceIn(0f, height.toFloat())
        val visibleTop = topInsetPx.coerceIn(0f, visibleBottom)
        mapView.mapWindow.focusRect =
            ScreenRect(ScreenPoint(0f, visibleTop), ScreenPoint(width.toFloat(), visibleBottom))
    }

    private fun applyCameraOnce(request: MapCameraRequest) {
        if (request.id == lastCameraRequestId || request.points.isEmpty()) return
        lastCameraRequestId = request.id
        // Applied from render() or the size listener once the view size and the overlay height are known.
        pendingCamera = request
        isCameraMovedByUser = false
    }

    /** Fits the last camera request into the new free area unless the user has moved the map since. */
    private fun refitIfUntouched() {
        if (pendingCamera == null && !isCameraMovedByUser) lastAppliedCamera?.let(::moveCamera)
    }

    /** Moves the camera, or keeps the request pending until the map has a size large enough to fit it. */
    private fun moveCamera(request: MapCameraRequest) {
        if (!isInsetKnown) return
        val points = request.points.map { Point(it.latitude, it.longitude) }
        val target =
            if (points.size == 1) {
                CameraPosition(points.first(), request.zoom ?: DEFAULT_ZOOM, 0f, 0f)
            } else {
                fittingPosition(points) ?: return
            }
        pendingCamera = null
        lastAppliedCamera = request
        map.move(target, Animation(Animation.Type.SMOOTH, CAMERA_ANIMATION_SECONDS), null)
    }

    /** Position fitting [points] into the area above the panel; null while the map has no usable size. */
    private fun fittingPosition(points: List<Point>): CameraPosition? {
        val south = points.minOf { it.latitude }
        val north = points.maxOf { it.latitude }
        val west = points.minOf { it.longitude }
        val east = points.maxOf { it.longitude }
        val geometry = Geometry.fromBoundingBox(BoundingBox(Point(south, west), Point(north, east)))
        val padding = FIT_PADDING_DP * density
        val width = mapView.mapWindow.width()
        val height = mapView.mapWindow.height()
        if (width <= 2 * padding || height <= 2 * padding) return null
        // Overlays leaving too little room fall back to the whole map.
        var visibleTop = topInsetPx
        var visibleBottom = height - bottomInsetPx
        if (visibleBottom - visibleTop <= 2 * padding) {
            visibleTop = 0f
            visibleBottom = height.toFloat()
        }
        val focusRect =
            ScreenRect(
                ScreenPoint(padding, visibleTop + padding),
                ScreenPoint(width - padding, visibleBottom - padding),
            )
        return map.cameraPosition(geometry, focusRect, 0f, 0f)
    }
}
