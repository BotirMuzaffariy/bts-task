package uz.muzaffariy.btstask.presentation.map

import uz.muzaffariy.btstask.domain.model.DomainGeoPointM

/** Everything the map should display; plain data so common code never touches Yandex types. */
data class MapState(
    val markers: List<MapMarker> = emptyList(),
    val polylines: List<MapPolyline> = emptyList(),
    val camera: MapCameraRequest? = null,
    /**
     * Height in dp of UI overlaying the bottom of the map; the camera centers and fits in the area above it.
     * Null until the overlay is measured: camera moves wait for it, so a fit is not hidden behind the overlay.
     */
    val bottomInsetDp: Float? = null,
    /** Height in dp of UI overlaying the top of the map (e.g. a banner); the camera keeps clear of it too. */
    val topInsetDp: Float = 0f,
)

/** Identifies a marker so the map can update it in place and report drags. */
enum class MarkerId { Pickup, Dropoff, User }

data class MapMarker(
    val id: MarkerId,
    val point: DomainGeoPointM,
    val isDraggable: Boolean = false,
    /** Whether the pickup location marker is drawn with its light green halo; other markers ignore it. */
    val hasHalo: Boolean = true,
)

enum class PolylineId { Route, LiveRoute }

/** [Primary] is the green order route, [Secondary] the lighter dashed live route from the user. */
enum class PolylineStyle { Primary, Secondary }

data class MapPolyline(
    val id: PolylineId,
    val points: List<DomainGeoPointM>,
    val style: PolylineStyle,
)

/**
 * One-shot camera command. The map applies a request only once per [id], so re-emitting the same state
 * does not fight the user's gestures; use a new id to move the camera again.
 *
 * A single point is centered with [zoom]; several points are fitted into view with padding.
 */
data class MapCameraRequest(
    val id: Long,
    val points: List<DomainGeoPointM>,
    val zoom: Float? = null,
)
