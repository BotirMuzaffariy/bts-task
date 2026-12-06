import Shared
import UIKit
import YandexMapsMobile

/// Creates one `YandexMapViewController` per map composable.
final class YandexMapViewFactory: MapViewFactory {
    func create(dragListener: MarkerDragListener) -> MapViewHandle {
        YandexMapViewController(dragListener: dragListener)
    }
}

/// Owns a `YMKMapView`, draws the shared `MapState` into it and reports marker drags back to Kotlin.
final class YandexMapViewController: UIViewController, MapViewHandle {
    private static let routeWidth: Float = 5
    private static let secondaryDash: Float = 10
    private static let secondaryGap: Float = 6
    private static let fitPadding: CGFloat = 64
    private static let defaultZoom: Float = 15
    private static let cameraAnimationSeconds: Float = 0.4
    private static let pinSize = CGSize(width: 28, height: 38)

    private let dragListener: MarkerDragListener
    private var mapView: YMKMapView!
    private var objects: YMKMapObjectCollection!
    private var placemarks: [MarkerId: YMKPlacemarkMapObject] = [:]
    private var polylines: [PolylineId: YMKPolylineMapObject] = [:]
    private var pendingState: MapState?
    private var lastCameraRequestId: Int64?
    /// Camera request waiting for the map to get a usable size and the overlay to be measured.
    private var pendingCamera: MapCameraRequest?
    private var isInsetKnown = false
    /// Last applied camera request; re-applied when the free map area changes, until the user moves the map.
    private var lastAppliedCamera: MapCameraRequest?
    private var isCameraMovedByUser = false
    private var topInsetPx: CGFloat = 0
    private var isMapKitStarted = false
    private var bottomInsetPx: CGFloat = 0

    // MapKit keeps drag listeners weakly, so the controller owns this strongly.
    private lazy var mapObjectDragListener = MarkerDragHandler { [weak self] markerId, point in
        self?.dragListener.onMarkerDragEnd(markerId: markerId, latitude: point.latitude, longitude: point.longitude)
    }

    // MapKit keeps size listeners weakly as well. The map window gets its size after the view's layout, so the
    // pending camera fit is retried here.
    private lazy var sizeListener = MapSizeHandler { [weak self] in
        guard let self else { return }
        self.applyFocusRect()
        if let camera = self.pendingCamera { self.moveCamera(camera) } else { self.refitIfUntouched() }
    }

    private lazy var cameraListener = CameraGestureHandler { [weak self] in self?.isCameraMovedByUser = true }

    // Location marker from the mockup (light green halo, white disc, green dot), used for pickup.
    private lazy var locationIcon = Self.locationIcon(color: UIColor(red: 0.298, green: 0.686, blue: 0.314, alpha: 1))
    private lazy var plainLocationIcon = Self.locationIcon(
        color: UIColor(red: 0.298, green: 0.686, blue: 0.314, alpha: 1), hasHalo: false)
    private var pickupHaloStates: [MarkerId: Bool] = [:]
    private func pickupIcon(hasHalo: Bool) -> UIImage { hasHalo ? locationIcon : plainLocationIcon }
    // User marker: light blue halo, white ring, blue dot (#2979FF) so it differs from the pickup marker.
    private lazy var userIcon = Self.locationIcon(
        color: UIColor(red: 0.161, green: 0.475, blue: 1, alpha: 1), ringRadius: 9, dotRadius: 6)
    private lazy var dropoffIcon = Self.pinIcon(color: UIColor(red: 0.298, green: 0.686, blue: 0.314, alpha: 1), size: Self.pinSize)

    init(dragListener: MarkerDragListener) {
        self.dragListener = dragListener
        super.init(nibName: nil, bundle: nil)
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) { fatalError("init(coder:) is not supported") }

    // MARK: MapViewHandle

    var viewController: UIViewController { self }

    func render(state: MapState) {
        guard isViewLoaded else {
            pendingState = state
            return
        }
        pendingState = nil
        let newTopInsetPx = CGFloat(state.topInsetDp) * UIScreen.main.scale
        let newBottomInsetPx = CGFloat(state.bottomInsetDp?.floatValue ?? 0) * UIScreen.main.scale
        let isFreeAreaChanged = newTopInsetPx != topInsetPx || newBottomInsetPx != bottomInsetPx
        topInsetPx = newTopInsetPx
        bottomInsetPx = newBottomInsetPx
        isInsetKnown = state.bottomInsetDp != nil
        applyFocusRect()
        renderMarkers(state.markers)
        renderPolylines(state.polylines)
        if let camera = state.camera { applyCameraOnce(camera) }
        if isInsetKnown, pendingCamera != nil {
            DispatchQueue.main.async { [weak self] in
                guard let self, let camera = self.pendingCamera else { return }
                self.moveCamera(camera)
            }
        } else if isFreeAreaChanged {
            DispatchQueue.main.async { [weak self] in self?.refitIfUntouched() }
        }
    }

    func dispose() {
        // Native objects may already be destroyed with the map view, so check isValid before touching them.
        placemarks.values.filter { $0.isValid }.forEach { $0.setDragListenerWith(nil) }
        placemarks.removeAll()
        pendingCamera = nil
        mapView?.mapWindow.removeSizeChangedListener(with: sizeListener)
        mapView?.mapWindow.map.removeCameraListener(with: cameraListener)
        polylines.removeAll()
        if let objects, objects.isValid { objects.clear() }
        stopMapKit()
    }

    // MARK: UIViewController

    override func loadView() {
        mapView = YMKMapView(frame: .zero)
        objects = mapView.mapWindow.map.mapObjects.add()
        mapView.mapWindow.addSizeChangedListener(with: sizeListener)
        mapView.mapWindow.map.addCameraListener(with: cameraListener)
        view = mapView
    }

    override func viewDidLoad() {
        super.viewDidLoad()
        if let state = pendingState { render(state: state) }
    }

    override func viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        applyFocusRect()
        if let camera = pendingCamera { moveCamera(camera) }
    }

    override func viewWillAppear(_ animated: Bool) {
        super.viewWillAppear(animated)
        startMapKit()
    }

    override func viewDidDisappear(_ animated: Bool) {
        super.viewDidDisappear(animated)
        stopMapKit()
    }

    private func startMapKit() {
        guard !isMapKitStarted else { return }
        isMapKitStarted = true
        YMKMapKit.sharedInstance().onStart()
    }

    private func stopMapKit() {
        guard isMapKitStarted else { return }
        isMapKitStarted = false
        YMKMapKit.sharedInstance().onStop()
    }

    // MARK: Markers and polylines

    private func renderMarkers(_ markers: [MapMarker]) {
        let wanted = Set(markers.map { $0.id })
        for id in placemarks.keys where !wanted.contains(id) {
            pickupHaloStates.removeValue(forKey: id)
            if let placemark = placemarks.removeValue(forKey: id), placemark.isValid { objects.remove(with: placemark) }
        }
        for marker in markers {
            let placemark = placemarks[marker.id] ?? createPlacemark(for: marker.id)
            if marker.id == .pickup && pickupHaloStates[marker.id] != marker.hasHalo {
                pickupHaloStates[marker.id] = marker.hasHalo
                placemark.setIconWith(pickupIcon(hasHalo: marker.hasHalo), style: YMKIconStyle())
            }
            let point = YMKPoint(latitude: marker.point.latitude, longitude: marker.point.longitude)
            if placemark.geometry.latitude != point.latitude || placemark.geometry.longitude != point.longitude {
                placemark.geometry = point
            }
            placemark.isDraggable = marker.isDraggable
        }
    }

    private func createPlacemark(for id: MarkerId) -> YMKPlacemarkMapObject {
        let placemark = objects.addPlacemark()
        let style = YMKIconStyle()
        let icon: UIImage
        switch id {
        case .pickup:
            icon = pickupIcon(hasHalo: true)
            placemark.zIndex = 1
        case .dropoff:
            icon = dropoffIcon
            style.anchor = NSValue(cgPoint: CGPoint(x: 0.5, y: 1))
            placemark.zIndex = 2
        default:
            icon = userIcon
            placemark.zIndex = 3
        }
        placemark.setIconWith(icon, style: style)
        placemark.userData = id
        placemark.setDragListenerWith(mapObjectDragListener)
        placemarks[id] = placemark
        return placemark
    }

    private func renderPolylines(_ wanted: [MapPolyline]) {
        let wantedIds = Set(wanted.map { $0.id })
        for id in polylines.keys where !wantedIds.contains(id) {
            if let polyline = polylines.removeValue(forKey: id), polyline.isValid { objects.remove(with: polyline) }
        }
        for polyline in wanted {
            let geometry = YMKPolyline(points: polyline.points.map { YMKPoint(latitude: $0.latitude, longitude: $0.longitude) })
            if let existing = polylines[polyline.id] {
                existing.geometry = geometry
            } else {
                polylines[polyline.id] = createPolyline(geometry, style: polyline.style)
            }
        }
    }

    private func createPolyline(_ geometry: YMKPolyline, style: PolylineStyle) -> YMKPolylineMapObject {
        let polyline = objects.addPolyline(with: geometry)
        polyline.strokeWidth = Self.routeWidth
        if style == .secondary {
            polyline.setStrokeColorWith(UIColor(red: 0.557, green: 0.557, blue: 0.576, alpha: 1))
            polyline.dashLength = Self.secondaryDash
            polyline.gapLength = Self.secondaryGap
        } else {
            polyline.setStrokeColorWith(UIColor(red: 0.298, green: 0.686, blue: 0.314, alpha: 1))
        }
        return polyline
    }

    // MARK: Camera

    /// Restricts the map's "visible area" to the part not covered by overlays so camera moves center there.
    private func applyFocusRect() {
        guard isViewLoaded else { return }
        let width = CGFloat(mapView.mapWindow.width())
        let height = CGFloat(mapView.mapWindow.height())
        guard width > 0, height > 0 else { return }
        let visibleBottom = min(max(height - bottomInsetPx, 0), height)
        let visibleTop = min(max(topInsetPx, 0), visibleBottom)
        mapView.mapWindow.focusRect = YMKScreenRect(
            topLeft: YMKScreenPoint(x: 0, y: Float(visibleTop)),
            bottomRight: YMKScreenPoint(x: Float(width), y: Float(visibleBottom))
        )
    }

    private func applyCameraOnce(_ request: MapCameraRequest) {
        guard request.id != lastCameraRequestId, !request.points.isEmpty else { return }
        lastCameraRequestId = request.id
        // Applied from render(state:) or the size listener once the view size and the overlay height are known.
        pendingCamera = request
        isCameraMovedByUser = false
    }

    /// Fits the last camera request into the new free area unless the user has moved the map since.
    private func refitIfUntouched() {
        guard pendingCamera == nil, !isCameraMovedByUser, let camera = lastAppliedCamera else { return }
        moveCamera(camera)
    }

    /// Moves the camera, or keeps the request pending until the map has a size large enough to fit it.
    private func moveCamera(_ request: MapCameraRequest) {
        guard isInsetKnown else { return }
        let map = mapView.mapWindow.map
        let points = request.points.map { YMKPoint(latitude: $0.latitude, longitude: $0.longitude) }
        let target: YMKCameraPosition
        if points.count == 1, let point = points.first {
            target = YMKCameraPosition(target: point, zoom: request.zoom?.floatValue ?? Self.defaultZoom, azimuth: 0, tilt: 0)
        } else {
            let south = points.map { $0.latitude }.min() ?? 0
            let north = points.map { $0.latitude }.max() ?? 0
            let west = points.map { $0.longitude }.min() ?? 0
            let east = points.map { $0.longitude }.max() ?? 0
            let geometry = YMKGeometry(boundingBox: YMKBoundingBox(
                southWest: YMKPoint(latitude: south, longitude: west),
                northEast: YMKPoint(latitude: north, longitude: east)
            ))
            let width = CGFloat(mapView.mapWindow.width())
            let height = CGFloat(mapView.mapWindow.height())
            let padding = Self.fitPadding * UIScreen.main.scale
            // MapKit asserts on a missing or empty focus rect, so fitting waits for a real size. A panel taller
            // than the map falls back to the whole map.
            guard width > 2 * padding, height > 2 * padding else { return }
            // Overlays leaving too little room fall back to the whole map.
            var visibleTop = topInsetPx
            var visibleBottom = height - bottomInsetPx
            if visibleBottom - visibleTop <= 2 * padding {
                visibleTop = 0
                visibleBottom = height
            }
            let focusRect = YMKScreenRect(
                topLeft: YMKScreenPoint(x: Float(padding), y: Float(visibleTop + padding)),
                bottomRight: YMKScreenPoint(x: Float(width - padding), y: Float(visibleBottom - padding))
            )
            target = map.cameraPosition(with: geometry, focus: focusRect, azimuth: 0, tilt: 0)
        }
        pendingCamera = nil
        lastAppliedCamera = request
        map.move(
            with: target,
            animation: YMKAnimation(type: .smooth, duration: Self.cameraAnimationSeconds),
            cameraCallback: nil
        )
    }

    // MARK: Icons

    private static func locationIcon(color: UIColor, ringRadius: CGFloat = 10, dotRadius: CGFloat = 4,
                                     hasHalo: Bool = true) -> UIImage {
        let size: CGFloat = 44
        return UIGraphicsImageRenderer(size: CGSize(width: size, height: size)).image { _ in
            let center = CGPoint(x: size / 2, y: size / 2)
            func circle(radius: CGFloat, offsetY: CGFloat = 0) -> UIBezierPath {
                UIBezierPath(ovalIn: CGRect(x: center.x - radius, y: center.y - radius + offsetY,
                                            width: radius * 2, height: radius * 2))
            }
            if hasHalo {
                color.withAlphaComponent(0.2).setFill()
                circle(radius: size / 2).fill()
            }
            UIColor.black.withAlphaComponent(0.2).setFill()
            circle(radius: ringRadius, offsetY: 1).fill()
            UIColor.white.setFill()
            circle(radius: ringRadius).fill()
            color.setFill()
            circle(radius: dotRadius).fill()
        }
    }

    private static func pinIcon(color: UIColor, size: CGSize) -> UIImage {
        UIGraphicsImageRenderer(size: size).image { _ in
            let radius = size.width / 2
            color.setFill()
            let tail = UIBezierPath()
            tail.move(to: CGPoint(x: 0, y: radius))
            tail.addLine(to: CGPoint(x: radius, y: size.height))
            tail.addLine(to: CGPoint(x: size.width, y: radius))
            tail.close()
            tail.fill()
            UIBezierPath(ovalIn: CGRect(x: 0, y: 0, width: size.width, height: size.width)).fill()
            UIColor.white.setFill()
            let inner = radius / 1.25
            UIBezierPath(ovalIn: CGRect(x: radius - inner / 2, y: radius - inner / 2, width: inner, height: inner)).fill()
        }
    }
}

/// Forwards the end of a marker drag with the marker's final position.
private final class MarkerDragHandler: NSObject, YMKMapObjectDragListener {
    private let onDragEnd: (MarkerId, YMKPoint) -> Void
    private var lastPoints: [ObjectIdentifier: YMKPoint] = [:]

    init(onDragEnd: @escaping (MarkerId, YMKPoint) -> Void) {
        self.onDragEnd = onDragEnd
    }

    func onMapObjectDragStart(with mapObject: YMKMapObject) {}

    func onMapObjectDrag(with mapObject: YMKMapObject, point: YMKPoint) {
        lastPoints[ObjectIdentifier(mapObject)] = point
    }

    func onMapObjectDragEnd(with mapObject: YMKMapObject) {
        guard let markerId = mapObject.userData as? MarkerId else { return }
        let key = ObjectIdentifier(mapObject)
        let point = (mapObject as? YMKPlacemarkMapObject)?.geometry ?? lastPoints[key]
        lastPoints[key] = nil
        if let point = point { onDragEnd(markerId, point) }
    }
}

/// Forwards map window size changes to a closure.
private final class MapSizeHandler: NSObject, YMKMapSizeChangedListener {
    private let onChange: () -> Void

    init(onChange: @escaping () -> Void) {
        self.onChange = onChange
    }

    func onMapWindowSizeChanged(with mapWindow: YMKMapWindow, newWidth: Int, newHeight: Int) {
        onChange()
    }
}

/// Reports camera moves made by the user's gestures.
private final class CameraGestureHandler: NSObject, YMKMapCameraListener {
    private let onGesture: () -> Void

    init(onGesture: @escaping () -> Void) {
        self.onGesture = onGesture
    }

    func onCameraPositionChanged(with map: YMKMap, cameraPosition: YMKCameraPosition,
                                 cameraUpdateReason: YMKCameraUpdateReason, finished: Bool) {
        if cameraUpdateReason == .gestures { onGesture() }
    }
}
