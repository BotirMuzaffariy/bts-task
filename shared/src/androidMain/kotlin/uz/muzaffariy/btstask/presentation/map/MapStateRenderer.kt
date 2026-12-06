package uz.muzaffariy.btstask.presentation.map

import android.content.Context
import android.graphics.PointF
import com.yandex.mapkit.Animation
import com.yandex.mapkit.ScreenPoint
import com.yandex.mapkit.ScreenRect
import com.yandex.mapkit.geometry.BoundingBox
import com.yandex.mapkit.geometry.Geometry
import com.yandex.mapkit.geometry.Point
import com.yandex.mapkit.geometry.Polyline
import com.yandex.mapkit.map.CameraPosition
import com.yandex.mapkit.map.IconStyle
import com.yandex.mapkit.map.MapObject
import com.yandex.mapkit.map.MapObjectCollection
import com.yandex.mapkit.map.MapObjectDragListener
import com.yandex.mapkit.map.PlacemarkMapObject
import com.yandex.mapkit.map.PolylineMapObject
import com.yandex.mapkit.map.SizeChangedListener
import com.yandex.mapkit.mapview.MapView
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import java.lang.ref.WeakReference

private const val PRIMARY_ROUTE_COLOR = 0xFF4CAF50.toInt()
private const val SECONDARY_ROUTE_COLOR = 0xFF8E8E93.toInt()
private const val ROUTE_WIDTH_DP = 5f
private const val SECONDARY_DASH_DP = 10f
private const val SECONDARY_GAP_DP = 6f
private const val FIT_PADDING_DP = 64f
private const val CAMERA_ANIMATION_SECONDS = 0.4f
private const val DEFAULT_ZOOM = 15f
private const val DROPOFF_ANCHOR_Y = 1f
private const val CENTER_ANCHOR = 0.5f
private const val USER_Z_INDEX = 3f
private const val DROPOFF_Z_INDEX = 2f
private const val PICKUP_Z_INDEX = 1f

/**
 * Diffs [MapState] into the objects of one [MapView]: placemarks and polylines are updated in place,
 * removed ones are deleted, and a camera request is applied once per id.
 */
internal class MapStateRenderer(
    context: Context,
    private val mapView: MapView,
    private val onMarkerDragged: (MarkerId, DomainGeoPointM) -> Unit,
) {
    private val density = context.resources.displayMetrics.density
    private val icons = MapMarkerIcons(context)
    private val map = mapView.mapWindow.map
    private val objects: MapObjectCollection = map.mapObjects.addCollection()
    private val placemarks = mutableMapOf<MarkerId, PlacemarkMapObject>()
    private val pickupHalo = mutableMapOf<MarkerId, Boolean>()
    private val polylines = mutableMapOf<PolylineId, PolylineMapObject>()
    private var lastCameraRequestId: Long? = null
    private var bottomInsetPx = 0f

    // MapKit keeps size listeners weakly; the focus rect depends on the view size, which arrives after layout.
    private val sizeListener = SizeChangedListener { _, _, _ -> applyFocusRect() }

    // The same reference must be passed to add and remove: WeakReference equality is identity.
    private val sizeListenerReference = WeakReference(sizeListener)

    init {
        mapView.mapWindow.addSizeChangedListener(sizeListenerReference)
    }

    // MapKit keeps drag listeners weakly, so this field is what keeps drag callbacks alive.
    private val dragListener =
        object : MapObjectDragListener {
            override fun onMapObjectDragStart(mapObject: MapObject) = Unit

            override fun onMapObjectDrag(
                mapObject: MapObject,
                point: Point,
            ) = Unit

            override fun onMapObjectDragEnd(mapObject: MapObject) {
                val placemark = mapObject as? PlacemarkMapObject ?: return
                val markerId = placemark.userData as? MarkerId ?: return
                val point = placemark.geometry
                onMarkerDragged(markerId, DomainGeoPointM(point.latitude, point.longitude))
            }
        }

    fun render(state: MapState) {
        if (!objects.isValid) return
        bottomInsetPx = state.bottomInsetDp * density
        applyFocusRect()
        renderMarkers(state.markers)
        renderPolylines(state.polylines)
        state.camera?.let(::applyCameraOnce)
    }

    /**
     * Releases map objects. When the tab is switched quickly the native map may already have destroyed
     * them, so every native object is checked with `isValid` before it is touched.
     */
    fun dispose() {
        mapView.mapWindow.removeSizeChangedListener(sizeListenerReference)
        placemarks.values.filter { it.isValid }.forEach { it.setDragListener(null) }
        placemarks.clear()
        pickupHalo.clear()
        polylines.clear()
        if (objects.isValid) map.mapObjects.remove(objects)
    }

    private fun renderMarkers(markers: List<MapMarker>) {
        val wantedIds = markers.map { it.id }.toSet()
        placemarks.keys.filterNot { it in wantedIds }.forEach { id ->
            pickupHalo.remove(id)
            placemarks.remove(id)?.takeIf { it.isValid }?.let { objects.remove(it) }
        }
        markers.forEach { marker ->
            val placemark = placemarks.getOrPut(marker.id) { createPlacemark(marker.id) }
            applyPickupHalo(marker, placemark)
            val point = Point(marker.point.latitude, marker.point.longitude)
            if (placemark.geometry != point) placemark.geometry = point
            placemark.isDraggable = marker.isDraggable
        }
    }

    /** Re-sets the pickup icon only when its style changed, since the same marker id is reused across states. */
    private fun applyPickupHalo(
        marker: MapMarker,
        placemark: PlacemarkMapObject,
    ) {
        if (marker.id != MarkerId.Pickup || pickupHalo[marker.id] == marker.hasHalo) return
        pickupHalo[marker.id] = marker.hasHalo
        val icon = if (marker.hasHalo) icons.pickupWithHalo else icons.pickupWithoutHalo
        placemark.setIcon(icon, IconStyle().setAnchor(PointF(CENTER_ANCHOR, CENTER_ANCHOR)))
    }

    private fun createPlacemark(id: MarkerId): PlacemarkMapObject {
        val placemark = objects.addPlacemark()
        placemark.userData = id
        placemark.setDragListener(WeakReference(dragListener))
        val (icon, anchorY, zIndex) =
            when (id) {
                MarkerId.Pickup -> Triple(icons.pickupWithHalo, CENTER_ANCHOR, PICKUP_Z_INDEX)
                MarkerId.Dropoff -> Triple(icons.dropoff, DROPOFF_ANCHOR_Y, DROPOFF_Z_INDEX)
                MarkerId.User -> Triple(icons.user, CENTER_ANCHOR, USER_Z_INDEX)
            }
        placemark.setIcon(icon, IconStyle().setAnchor(PointF(CENTER_ANCHOR, anchorY)))
        placemark.zIndex = zIndex
        return placemark
    }

    private fun renderPolylines(wanted: List<MapPolyline>) {
        val wantedIds = wanted.map { it.id }.toSet()
        polylines.keys.filterNot { it in wantedIds }.forEach { id ->
            polylines.remove(id)?.takeIf { it.isValid }?.let { objects.remove(it) }
        }
        wanted.forEach { polyline ->
            val geometry = Polyline(polyline.points.map { Point(it.latitude, it.longitude) })
            val existing = polylines[polyline.id]
            if (existing == null) {
                polylines[polyline.id] = createPolyline(geometry, polyline.style)
            } else {
                existing.geometry = geometry
            }
        }
    }

    private fun createPolyline(
        geometry: Polyline,
        style: PolylineStyle,
    ): PolylineMapObject =
        objects.addPolyline(geometry).apply {
            strokeWidth = ROUTE_WIDTH_DP
            when (style) {
                PolylineStyle.Primary -> setStrokeColor(PRIMARY_ROUTE_COLOR)
                PolylineStyle.Secondary -> {
                    setStrokeColor(SECONDARY_ROUTE_COLOR)
                    dashLength = SECONDARY_DASH_DP
                    gapLength = SECONDARY_GAP_DP
                }
            }
        }

    /** Restricts the map's "visible area" to the part not covered by overlays so camera moves center there. */
    private fun applyFocusRect() {
        val width = mapView.mapWindow.width()
        val height = mapView.mapWindow.height()
        if (width <= 0 || height <= 0) return
        val visibleBottom = (height - bottomInsetPx).coerceIn(0f, height.toFloat())
        mapView.mapWindow.focusRect = ScreenRect(ScreenPoint(0f, 0f), ScreenPoint(width.toFloat(), visibleBottom))
    }

    private fun applyCameraOnce(request: MapCameraRequest) {
        if (request.id == lastCameraRequestId || request.points.isEmpty()) return
        lastCameraRequestId = request.id
        // Fitting needs the view size, which is unknown until the first layout pass.
        mapView.post { moveCamera(request) }
    }

    private fun moveCamera(request: MapCameraRequest) {
        val points = request.points.map { Point(it.latitude, it.longitude) }
        val target =
            if (points.size == 1) {
                CameraPosition(points.first(), request.zoom ?: DEFAULT_ZOOM, 0f, 0f)
            } else {
                fittingPosition(points)
            }
        map.move(target, Animation(Animation.Type.SMOOTH, CAMERA_ANIMATION_SECONDS), null)
    }

    private fun fittingPosition(points: List<Point>): CameraPosition {
        val south = points.minOf { it.latitude }
        val north = points.maxOf { it.latitude }
        val west = points.minOf { it.longitude }
        val east = points.maxOf { it.longitude }
        val geometry = Geometry.fromBoundingBox(BoundingBox(Point(south, west), Point(north, east)))
        val padding = FIT_PADDING_DP * density
        val width = mapView.mapWindow.width()
        val height = mapView.mapWindow.height()
        val visibleBottom = height - bottomInsetPx
        val focusRect =
            if (width > 2 * padding && visibleBottom > 2 * padding) {
                ScreenRect(
                    ScreenPoint(padding, padding),
                    ScreenPoint(width - padding, visibleBottom - padding),
                )
            } else {
                null
            }
        return map.cameraPosition(geometry, focusRect, 0f, 0f)
    }
}
