package com.example.map.ui.components.map

import android.graphics.PointF
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.map.domain.model.geo.GeoPoint
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.MultiLineString
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon
import android.view.MotionEvent
import android.util.Log

private const val OPENFREEMAP_STYLE =
    "https://tiles.openfreemap.org/styles/liberty"
private const val SELECTED_ROAD_SOURCE_ID = "trip-map-selected-road-source"
private const val SELECTED_ROAD_LAYER_ID = "trip-map-selected-road-layer"
private const val OVERLAY_ID_PREFIX = "trip-map-overlay-"

@Composable
fun TripMap(
    modifier: Modifier = Modifier,
    polylines: List<TripMapPolyline> = emptyList(),
    markers: List<TripMapMarker> = emptyList(),
    polygons: List<TripMapPolygon> = emptyList(),
    allowRoadSelection: Boolean = false,
    onRoadSelected: (GeoPoint) -> Unit = {},
    cameraTarget: GeoPoint? = null,
    cameraZoom: Double = 6.0,
    styleUri: String = OPENFREEMAP_STYLE
) {
    var isFullscreen by rememberSaveable { mutableStateOf(false) }
    var cameraLatitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var cameraLongitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var cameraZoomSnapshot by rememberSaveable { mutableStateOf(5.2) }
    var cameraBearingSnapshot by rememberSaveable { mutableStateOf(0.0) }
    var cameraTiltSnapshot by rememberSaveable { mutableStateOf(0.0) }
    val cameraSnapshot = if (cameraLatitude != null && cameraLongitude != null) {
        TripMapCamera(
            latitude = requireNotNull(cameraLatitude),
            longitude = requireNotNull(cameraLongitude),
            zoom = cameraZoomSnapshot,
            bearing = cameraBearingSnapshot,
            tilt = cameraTiltSnapshot
        )
    } else {
        null
    }
    var selectedRoad by remember { mutableStateOf<Feature?>(null) }
    var cameraRestoreKey by remember { mutableIntStateOf(0) }
    val currentOnRoadSelected by rememberUpdatedState(onRoadSelected)

    Box(modifier = modifier.testTag("trip_map_container")) {
        if (!isFullscreen) {
            MapLibreSurface(
                modifier = Modifier.fillMaxSize(),
                polylines = polylines,
                markers = markers,
                polygons = polygons,
                selectedRoad = selectedRoad,
                onSelectedRoadChange = { feature, point ->
                    selectedRoad = feature
                    if (point != null) currentOnRoadSelected(point)
                },
                allowRoadSelection = allowRoadSelection,
                cameraTarget = cameraTarget,
                cameraZoom = cameraZoom,
                initialCamera = cameraSnapshot,
                preserveInitialCamera = true,
                onCameraChanged = {
                    cameraLatitude = it.latitude
                    cameraLongitude = it.longitude
                    cameraZoomSnapshot = it.zoom
                    cameraBearingSnapshot = it.bearing
                    cameraTiltSnapshot = it.tilt
                },
                cameraRestoreKey = cameraRestoreKey,
                styleUri = styleUri
            )

            MapControlButton(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp),
                description = "Powiększ mapę",
                icon = Icons.Default.Fullscreen,
                onClick = { isFullscreen = true }
            )
        }
    }

    if (isFullscreen) {
        Dialog(
            onDismissRequest = {
                isFullscreen = false
                cameraRestoreKey++
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF202020))
                    .testTag("trip_map_fullscreen")
            ) {
                MapLibreSurface(
                    modifier = Modifier.fillMaxSize(),
                    polylines = polylines,
                    markers = markers,
                    polygons = polygons,
                    selectedRoad = selectedRoad,
                    onSelectedRoadChange = { feature, point ->
                        selectedRoad = feature
                        if (point != null) currentOnRoadSelected(point)
                    },
                    allowRoadSelection = allowRoadSelection,
                    cameraTarget = cameraTarget,
                    cameraZoom = cameraZoom,
                    initialCamera = cameraSnapshot,
                    preserveInitialCamera = true,
                    onCameraChanged = {
                        cameraLatitude = it.latitude
                        cameraLongitude = it.longitude
                        cameraZoomSnapshot = it.zoom
                        cameraBearingSnapshot = it.bearing
                        cameraTiltSnapshot = it.tilt
                    },
                    cameraRestoreKey = cameraRestoreKey,
                    styleUri = styleUri
                )

                MapControlButton(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    description = "Zamknij pełny ekran",
                    icon = Icons.Default.Close,
                    onClick = {
                        isFullscreen = false
                        cameraRestoreKey++
                    }
                )
            }
        }
    }
}

@Composable
private fun MapControlButton(
    modifier: Modifier,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier,
        color = Color(0xDD202020),
        shape = RoundedCornerShape(10.dp)
    ) {
        IconButton(onClick = onClick) {
            Icon(icon, contentDescription = description, tint = Color.White)
        }
    }
}

@Composable
private fun MapLibreSurface(
    modifier: Modifier,
    polylines: List<TripMapPolyline>,
    markers: List<TripMapMarker>,
    polygons: List<TripMapPolygon>,
    selectedRoad: Feature?,
    onSelectedRoadChange: (Feature?, GeoPoint?) -> Unit,
    allowRoadSelection: Boolean,
    cameraTarget: GeoPoint?,
    cameraZoom: Double,
    initialCamera: TripMapCamera?,
    preserveInitialCamera: Boolean,
    onCameraChanged: (TripMapCamera) -> Unit,
    cameraRestoreKey: Int,
    styleUri: String
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnSelectedRoadChange by rememberUpdatedState(onSelectedRoadChange)
    val currentOnCameraChanged by rememberUpdatedState(onCameraChanged)
    val currentAllowRoadSelection by rememberUpdatedState(allowRoadSelection)
    val mapView = remember(context) {
        MapLibre.getInstance(context.applicationContext)

        MapView(context).also { mapView ->
            mapView.onCreate(null)

            mapView.setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN,
                    MotionEvent.ACTION_POINTER_DOWN,
                    MotionEvent.ACTION_MOVE -> {
                        view.parent?.requestDisallowInterceptTouchEvent(true)
                    }

                    MotionEvent.ACTION_UP,
                    MotionEvent.ACTION_CANCEL -> {
                        view.parent?.requestDisallowInterceptTouchEvent(false)
                    }
                }
                false
            }
        }
    }

    var mapLibreMap by remember(mapView) { mutableStateOf<MapLibreMap?>(null) }
    var loadedStyle by remember(mapView) { mutableStateOf<org.maplibre.android.maps.Style?>(null) }
    var roadLayerIds by remember(mapView) { mutableStateOf(emptyArray<String>()) }
    var selectedRoadSource by remember(mapView) { mutableStateOf<GeoJsonSource?>(null) }
    var hasRequestedMap by remember(mapView) { mutableStateOf(false) }
    var overlayIds by remember(mapView) { mutableStateOf(emptyList<Pair<String, String>>()) }
    var hasInitializedCamera by remember(mapView) { mutableStateOf(false) }
    val latestInitialCamera by rememberUpdatedState(initialCamera)
    val latestCameraTarget by rememberUpdatedState(cameraTarget)
    val latestCameraZoom by rememberUpdatedState(cameraZoom)

    DisposableEffect(mapView, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        val lifecycle = lifecycleOwner.lifecycle
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            mapView.onStart()
        }
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            mapView.onResume()
        }

        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onDestroy()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { mapView },
        update = {
            if (!hasRequestedMap) {
                hasRequestedMap = true
                mapView.getMapAsync { map ->
                    mapLibreMap = map
                    map.uiSettings.apply {
                        isScrollGesturesEnabled = true
                        isZoomGesturesEnabled = true
                        isRotateGesturesEnabled = true
                        isTiltGesturesEnabled = true
                        isDoubleTapGesturesEnabled = true
                    }
                    map.addOnMapClickListener { latLng ->
                        if (!currentAllowRoadSelection) {
                            false
                        } else {
                            val screenPoint: PointF =
                                map.projection.toScreenLocation(latLng)
                            val feature = roadLayerIds
                                .takeIf { it.isNotEmpty() }
                                ?.let { ids ->
                                    map.queryRenderedFeatures(screenPoint, *ids)
                                }
                                ?.firstOrNull { rendered ->
                                    val geometry = rendered.geometry()
                                    val featureClass = rendered.getStringProperty("class")
                                    (geometry is LineString || geometry is MultiLineString) &&
                                            featureClass != "rail" &&
                                            featureClass != "transit"
                                }

                            val selectedPoint = if (feature == null) {
                                null
                            } else {
                                GeoPoint(latLng.latitude, latLng.longitude)
                            }
                            currentOnSelectedRoadChange(feature, selectedPoint)
                            feature != null
                        }
                    }
                    map.addOnCameraIdleListener {
                        val position = map.cameraPosition
                        position.target?.let { target ->
                            currentOnCameraChanged(
                                TripMapCamera(
                                    latitude = target.latitude,
                                    longitude = target.longitude,
                                    zoom = position.zoom,
                                    bearing = position.bearing,
                                    tilt = position.tilt
                                )
                            )
                        }
                    }
                }
            }
        }
    )

    LaunchedEffect(mapLibreMap, styleUri) {
        val map = mapLibreMap ?: return@LaunchedEffect

        loadedStyle = null
        roadLayerIds = emptyArray()
        selectedRoadSource = null
        overlayIds = emptyList()

        map.setStyle(styleUri) { style ->
            roadLayerIds = style.layers
                .filterIsInstance<LineLayer>()
                .filter { it.sourceLayer == "transportation" }
                .map { it.id }
                .toTypedArray()

            val source = GeoJsonSource(
                SELECTED_ROAD_SOURCE_ID,
                FeatureCollection.fromFeatures(emptyArray())
            )
            style.addSource(source)
            style.addLayer(
                LineLayer(
                    SELECTED_ROAD_LAYER_ID,
                    SELECTED_ROAD_SOURCE_ID
                ).withProperties(
                    PropertyFactory.lineColor("#00B7FF"),
                    PropertyFactory.lineWidth(7f),
                    PropertyFactory.lineOpacity(0.9f),
                    PropertyFactory.lineCap("round"),
                    PropertyFactory.lineJoin("round")
                )
            )
            selectedRoadSource = source

            if (!hasInitializedCamera) {
                val startingCamera = latestInitialCamera
                    ?: latestCameraTarget?.let {
                        TripMapCamera(
                            it.latitude,
                            it.longitude,
                            latestCameraZoom
                        )
                    }
                    ?: TripMapCamera(51.5, 19.0, 5.2)

                map.cameraPosition = startingCamera.toCameraPosition()
                hasInitializedCamera = true
            }

            loadedStyle = style
        }
    }

    LaunchedEffect(selectedRoad, selectedRoadSource) {
        val source = selectedRoadSource ?: return@LaunchedEffect
        val features: Array<Feature> = if (selectedRoad == null) {
            emptyArray()
        } else {
            arrayOf(requireNotNull(selectedRoad))
        }
        source.setGeoJson(FeatureCollection.fromFeatures(features))
    }

    LaunchedEffect(
        mapLibreMap,
        loadedStyle,
        polylines,
        markers,
        polygons,
        cameraTarget,
        cameraZoom,
        preserveInitialCamera
    ) {
        val map = mapLibreMap ?: return@LaunchedEffect
        val style = loadedStyle ?: return@LaunchedEffect

        overlayIds.forEach { (layerId, sourceId) ->
            style.removeLayer(layerId)
            style.removeSource(sourceId)
        }
        val newOverlayIds = mutableListOf<Pair<String, String>>()

        polygons.forEachIndexed { index, polygon ->
            val ring = polygon.points.map { it.toMapLibrePoint() }.toMutableList()
            if (ring.size >= 3 && ring.first() != ring.last()) ring += ring.first()
            if (ring.size < 4) return@forEachIndexed

            val sourceId = "$OVERLAY_ID_PREFIX-polygon-source-$index"
            val layerId = "$OVERLAY_ID_PREFIX-polygon-layer-$index"
            style.addSource(
                GeoJsonSource(
                    sourceId,
                    FeatureCollection.fromFeatures(
                        arrayOf(
                            Feature.fromGeometry(
                                Polygon.fromLngLats(listOf(ring))
                            )
                        )
                    )
                )
            )
            style.addLayer(
                FillLayer(layerId, sourceId).withProperties(
                    PropertyFactory.fillColor(polygon.fillColor),
                    PropertyFactory.fillOpacity(polygon.fillOpacity),
                    PropertyFactory.fillOutlineColor(polygon.outlineColor)
                )
            )
            newOverlayIds += layerId to sourceId
        }

        polylines.forEachIndexed { index, line ->
            val points = line.points.map { it.toMapLibrePoint() }
            if (points.size < 2) return@forEachIndexed

            val sourceId = "$OVERLAY_ID_PREFIX-line-source-$index"
            val layerId = "$OVERLAY_ID_PREFIX-line-layer-$index"
            style.addSource(
                GeoJsonSource(
                    sourceId,
                    FeatureCollection.fromFeatures(
                        arrayOf(
                            Feature.fromGeometry(LineString.fromLngLats(points))
                        )
                    )
                )
            )
            style.addLayer(
                LineLayer(layerId, sourceId).withProperties(
                    PropertyFactory.lineColor(line.color),
                    PropertyFactory.lineWidth(line.width),
                    PropertyFactory.lineCap("round"),
                    PropertyFactory.lineJoin("round")
                )
            )
            newOverlayIds += layerId to sourceId
        }

        markers.forEachIndexed { index, marker ->
            val sourceId = "$OVERLAY_ID_PREFIX-marker-source-$index"
            val layerId = "$OVERLAY_ID_PREFIX-marker-layer-$index"
            style.addSource(
                GeoJsonSource(
                    sourceId,
                    FeatureCollection.fromFeatures(
                        arrayOf(Feature.fromGeometry(marker.point.toMapLibrePoint()))
                    )
                )
            )
            style.addLayer(
                CircleLayer(layerId, sourceId).withProperties(
                    PropertyFactory.circleColor(marker.color),
                    PropertyFactory.circleRadius(marker.radius),
                    PropertyFactory.circleStrokeColor(marker.strokeColor),
                    PropertyFactory.circleStrokeWidth(2f)
                )
            )
            newOverlayIds += layerId to sourceId
        }
        overlayIds = newOverlayIds

        if (cameraTarget != null) {
            map.animateCamera(
                CameraUpdateFactory.newCameraPosition(
                    CameraPosition.Builder()
                        .target(LatLng(cameraTarget.latitude, cameraTarget.longitude))
                        .zoom(cameraZoom)
                        .build()
                ),
                450
            )
        } else if (preserveInitialCamera && initialCamera != null) {
            map.animateCamera(
                CameraUpdateFactory.newCameraPosition(
                    initialCamera.toCameraPosition()
                ),
                250
            )
        } else {
            val fitPoints = polylines.flatMap { it.points } +
                    markers.map { it.point } +
                    polygons.flatMap { it.points }
            fitMapToPoints(mapView, map, fitPoints)
        }
    }

    LaunchedEffect(cameraRestoreKey, mapLibreMap) {
        if (cameraRestoreKey == 0) return@LaunchedEffect
        val map = mapLibreMap ?: return@LaunchedEffect
        initialCamera?.let { snapshot ->
            map.animateCamera(
                CameraUpdateFactory.newCameraPosition(snapshot.toCameraPosition()),
                350
            )
        }
    }
}

private fun fitMapToPoints(
    mapView: MapView,
    map: MapLibreMap,
    points: List<GeoPoint>
) {
    if (points.isEmpty()) return

    val invalidPoint = points.firstOrNull {
        !it.latitude.isFinite() ||
                it.latitude !in -90.0..90.0 ||
                !it.longitude.isFinite() ||
                it.longitude !in -180.0..180.0
    }

    if (invalidPoint != null) {
        Log.e(
            "TripMap",
            "Cannot fit the camera: invalid coordinate $invalidPoint."
        )
        return
    }

    val uniquePoints = points.distinct()

    if (uniquePoints.size == 1) {
        val point = uniquePoints.first()

        try {
            map.animateCamera(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(point.latitude, point.longitude),
                    11.0
                ),
                350
            )
        } catch (exception: RuntimeException) {
            Log.e("TripMap", "Failed to move the camera to a point.", exception)
        }

        return
    }

    val bounds = try {
        LatLngBounds.Builder().apply {
            uniquePoints.forEach {
                include(LatLng(it.latitude, it.longitude))
            }
        }.build()
    } catch (exception: RuntimeException) {
        Log.e("TripMap", "Failed to build camera bounds.", exception)
        return
    }

    mapView.post {
        try {
            map.animateCamera(
                CameraUpdateFactory.newLatLngBounds(bounds, 56),
                350
            )
        } catch (exception: RuntimeException) {
            Log.e("TripMap", "Failed to animate the camera to bounds.", exception)
        }
    }
}

private fun GeoPoint.toMapLibrePoint(): Point =
    Point.fromLngLat(longitude, latitude)

private fun TripMapCamera.toCameraPosition(): CameraPosition =
    CameraPosition.Builder()
        .target(LatLng(latitude, longitude))
        .zoom(zoom)
        .bearing(bearing)
        .tilt(tilt)
        .build()
