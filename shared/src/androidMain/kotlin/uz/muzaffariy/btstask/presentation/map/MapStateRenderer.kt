package uz.muzaffariy.btstask.presentation.map

import android.content.Context
import android.graphics.PointF
import com.yandex.mapkit.geometry.Point
import com.yandex.mapkit.geometry.Polyline
import com.yandex.mapkit.map.IconStyle
import com.yandex.mapkit.map.MapObject
import com.yandex.mapkit.map.MapObjectCollection
import com.yandex.mapkit.map.MapObjectDragListener
import com.yandex.mapkit.map.PlacemarkMapObject
import com.yandex.mapkit.map.PolylineMapObject
import com.yandex.mapkit.mapview.MapView
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import java.lang.ref.WeakReference

private const val PRIMARY_ROUTE_COLOR = 0xFF4CAF50.toInt()
private const val SECONDARY_ROUTE_COLOR = 0xFF8E8E93.toInt()
private const val ROUTE_WIDTH_DP = 5f
private const val SECONDARY_DASH_DP = 10f
private const val SECONDARY_GAP_DP = 6f
private const val DROPOFF_ANCHOR_Y = 1f
private const val CENTER_ANCHOR = 0.5f
private const val USER_Z_INDEX = 3f
private const val DROPOFF_Z_INDEX = 2f
private const val PICKUP_Z_INDEX = 1f

/**
 * Diffs [MapState] into the objects of one [MapView]: placemarks and polylines are updated in place,
 * removed ones are deleted; the camera is handled by [MapCameraController].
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
    private val camera = MapCameraController(mapView, density)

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
        renderMarkers(state.markers)
        renderPolylines(state.polylines)
        camera.update(state)
    }

    /**
     * Releases map objects. When the tab is switched quickly the native map may already have destroyed
     * them, so every native object is checked with `isValid` before it is touched.
     */
    fun dispose() {
        camera.dispose()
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
}
