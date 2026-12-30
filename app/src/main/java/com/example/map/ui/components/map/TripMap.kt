package com.example.map.ui.components.map

import android.graphics.PointF
import android.graphics.RectF
import android.util.Log
import android.view.MotionEvent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Route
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
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.map.domain.geo.GeoBounds
import com.example.map.domain.model.geo.CountryShape
import com.example.map.domain.model.geo.GeoPoint
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.Layer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.MultiLineString
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon
import kotlin.math.roundToInt

internal const val OPENFREEMAP_STYLE =
    "https://tiles.openfreemap.org/styles/liberty"
private const val SELECTED_ROAD_SOURCE_ID = "trip-map-selected-road-source"
private const val SELECTED_ROAD_LAYER_ID = "trip-map-selected-road-layer"
private const val OVERLAY_ID_PREFIX = "trip-map-overlay-"
private const val ROUTE_FIT_PADDING_DP = 32f
private const val ROUTE_TOUCH_RADIUS_DP = 24f
private const val MAX_FOCUS_INSET_RATIO = 0.6f

@Composable
fun TripMap(
    modifier: Modifier = Modifier,
    isFullscreen: Boolean = false,
    onFullscreenChange: (Boolean) -> Unit = {},
    polylines: List<TripMapPolyline> = emptyList(),
    markers: List<TripMapMarker> = emptyList(),
    polygons: List<TripMapPolygon> = emptyList(),
    countries: List<CountryShape> = emptyList(),
    highlightedCountryCode: String? = null,
    onCountryClick: ((String) -> Unit)? = null,
    allowRoadSelection: Boolean = false,
    onRoadSelected: (GeoPoint) -> Unit = {},
    onRouteClick: ((String) -> Unit)? = null,
    focusedRouteIds: Set<String> = emptySet(),
    focusBottomInsetPx: Int = 0,
    cameraTarget: GeoPoint? = null,
    cameraZoom: Double = 6.0,
    isInteractive: Boolean = true,
    overlayTopInsetPx: Int = 0,
    styleUri: String = OPENFREEMAP_STYLE,
) {
    var cameraLatitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var cameraLongitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var cameraZoomSnapshot by rememberSaveable { mutableStateOf(5.2) }
    var cameraBearingSnapshot by rememberSaveable { mutableStateOf(0.0) }
    var cameraTiltSnapshot by rememberSaveable { mutableStateOf(0.0) }
    var isFollowingRoute by rememberSaveable { mutableStateOf(true) }
    var fitRouteRequest by remember { mutableIntStateOf(0) }
    val statusBarHeight = WindowInsets.statusBars.getTop(LocalDensity.current)

    val cameraSnapshot =
        if (cameraLatitude != null && cameraLongitude != null) {
            TripMapCamera(
                latitude = requireNotNull(cameraLatitude),
                longitude = requireNotNull(cameraLongitude),
                zoom = cameraZoomSnapshot,
                bearing = cameraBearingSnapshot,
                tilt = cameraTiltSnapshot,
            )
        } else {
            null
        }

    var selectedRoad by remember { mutableStateOf<Feature?>(null) }
    val currentOnRoadSelected by rememberUpdatedState(onRoadSelected)

    Box(
        modifier =
            modifier.testTag(
                if (isFullscreen) "trip_map_fullscreen" else "trip_map_container",
            ),
    ) {
        MapLibreSurface(
            modifier = Modifier.fillMaxSize(),
            polylines = polylines,
            markers = markers,
            polygons = polygons,
            countries = countries,
            highlightedCountryCode = highlightedCountryCode,
            onCountryClick = onCountryClick,
            selectedRoad = selectedRoad,
            onSelectedRoadChange = { feature, point ->
                selectedRoad = feature
                if (point != null) currentOnRoadSelected(point)
            },
            allowRoadSelection = allowRoadSelection,
            onRouteClick = onRouteClick,
            focusedRouteIds = focusedRouteIds,
            focusBottomInsetPx = focusBottomInsetPx,
            cameraTarget = cameraTarget,
            cameraZoom = cameraZoom,
            initialCamera = cameraSnapshot,
            onCameraChanged = {
                cameraLatitude = it.latitude
                cameraLongitude = it.longitude
                cameraZoomSnapshot = it.zoom
                cameraBearingSnapshot = it.bearing
                cameraTiltSnapshot = it.tilt
            },
            isFollowingRoute = isFollowingRoute,
            onFollowingRouteChange = { isFollowingRoute = it },
            fitRouteRequest = fitRouteRequest,
            topInsetPx = (if (isFullscreen) statusBarHeight else 0) + overlayTopInsetPx,
            isInteractive = isInteractive,
            styleUri = styleUri,
        )

        val hasRouteToFit =
            remember(polylines, markers, polygons) { routeFitPoints(polylines, markers, polygons).isNotEmpty() }
        val isFitRouteButtonVisible =
            hasRouteToFit && !isFollowingRoute && focusedRouteIds.isEmpty() && cameraTarget == null

        if (!isInteractive) {
            Box(modifier = Modifier.matchParentSize().pointerInput(Unit) { keepTouchesAwayFromTheMap() })
        } else {
            Column(
                modifier =
                    Modifier
                        .align(if (isFullscreen) Alignment.TopEnd else Alignment.BottomEnd)
                        .padding(if (isFullscreen) 12.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (isFitRouteButtonVisible && !isFullscreen) {
                    FitRouteButton(onClick = { fitRouteRequest++ })
                }

                MapControlButton(
                    modifier = Modifier,
                    description =
                        if (isFullscreen) {
                            "Zamknij pełny ekran"
                        } else {
                            "Powiększ mapę"
                        },
                    icon =
                        if (isFullscreen) {
                            Icons.Default.Close
                        } else {
                            Icons.Default.Fullscreen
                        },
                    onClick = { onFullscreenChange(!isFullscreen) },
                )

                if (isFitRouteButtonVisible && isFullscreen) {
                    FitRouteButton(onClick = { fitRouteRequest++ })
                }
            }
        }
    }
}

private suspend fun PointerInputScope.keepTouchesAwayFromTheMap() {
    awaitPointerEventScope {
        while (true) awaitPointerEvent()
    }
}

@Composable
private fun FitRouteButton(onClick: () -> Unit) {
    MapControlButton(
        modifier = Modifier.testTag("trip_map_fit_route_button"),
        description = "Pokaż całą trasę",
        icon = Icons.Default.Route,
        onClick = onClick,
    )
}

@Composable
private fun MapControlButton(
    modifier: Modifier,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier,
        color = Color(0xDD202020),
        shape = RoundedCornerShape(10.dp),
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
    countries: List<CountryShape>,
    highlightedCountryCode: String?,
    onCountryClick: ((String) -> Unit)?,
    selectedRoad: Feature?,
    onSelectedRoadChange: (Feature?, GeoPoint?) -> Unit,
    allowRoadSelection: Boolean,
    onRouteClick: ((String) -> Unit)?,
    focusedRouteIds: Set<String>,
    focusBottomInsetPx: Int,
    cameraTarget: GeoPoint?,
    cameraZoom: Double,
    initialCamera: TripMapCamera?,
    onCameraChanged: (TripMapCamera) -> Unit,
    isFollowingRoute: Boolean,
    onFollowingRouteChange: (Boolean) -> Unit,
    fitRouteRequest: Int,
    topInsetPx: Int,
    isInteractive: Boolean,
    styleUri: String,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnSelectedRoadChange by rememberUpdatedState(onSelectedRoadChange)
    val currentOnCameraChanged by rememberUpdatedState(onCameraChanged)
    val currentAllowRoadSelection by rememberUpdatedState(allowRoadSelection)
    val currentOnRouteClick by rememberUpdatedState(onRouteClick)
    val currentOnCountryClick by rememberUpdatedState(onCountryClick)
    val latestIsInteractive by rememberUpdatedState(isInteractive)
    val currentOnFollowingRouteChange by rememberUpdatedState(onFollowingRouteChange)
    val latestIsFollowingRoute by rememberUpdatedState(isFollowingRoute)
    val latestFocusedRouteIds by rememberUpdatedState(focusedRouteIds)
    val mapView =
        remember(context) {
            MapLibre.getInstance(context.applicationContext)

            MapView(
                context,
                MapLibreMapOptions().textureMode(true),
            ).also { mapView ->
                mapView.onCreate(null)

                mapView.setOnTouchListener { view, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN,
                        MotionEvent.ACTION_POINTER_DOWN,
                        MotionEvent.ACTION_MOVE,
                        -> {
                            view.parent?.requestDisallowInterceptTouchEvent(true)
                        }

                        MotionEvent.ACTION_UP,
                        MotionEvent.ACTION_CANCEL,
                        -> {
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
    val initialCameraAtMount = remember(mapView) { initialCamera }
    var hasObservedInitialFit by remember(mapView) { mutableStateOf(false) }
    var lastFitPoints by remember(mapView) {
        mutableStateOf<Set<GeoPoint>?>(null)
    }
    var appliedCameraTarget by remember(mapView) {
        mutableStateOf(cameraTarget)
    }
    var appliedCameraZoom by remember(mapView) {
        mutableStateOf(cameraZoom)
    }

    val fitPoints = remember(polylines, markers, polygons) { routeFitPoints(polylines, markers, polygons) }
    val fitPointSet = remember(fitPoints) { fitPoints.toSet() }
    val latestFitPoints by rememberUpdatedState(fitPoints)
    val latestTopInsetPx by rememberUpdatedState(topInsetPx)
    var mapSize by remember(mapView) { mutableStateOf(IntSize.Zero) }
    var fittedLayout by remember(mapView) { mutableStateOf<Pair<IntSize, Int>?>(null) }
    var shownFocusedRouteIds by remember(mapView) { mutableStateOf(emptySet<String>()) }

    fun fitRoute(map: MapLibreMap) {
        fitMapToPoints(mapView, map, latestFitPoints, topInsetPx = latestTopInsetPx)
        fittedLayout = mapSize to latestTopInsetPx
        currentOnFollowingRouteChange(true)
    }

    var mapViewStarted by remember(mapView) { mutableStateOf(false) }
    var mapViewResumed by remember(mapView) { mutableStateOf(false) }

    DisposableEffect(mapView, lifecycleOwner) {
        val lifecycle = lifecycleOwner.lifecycle

        fun startMapView() {
            if (!mapViewStarted) {
                mapView.onStart()
                mapViewStarted = true
            }
        }

        fun resumeMapView() {
            startMapView()
            if (!mapViewResumed) {
                mapView.onResume()
                mapViewResumed = true
            }
        }

        fun pauseMapView() {
            if (mapViewResumed) {
                mapView.onPause()
                mapViewResumed = false
            }
        }

        fun stopMapView() {
            pauseMapView()
            if (mapViewStarted) {
                mapView.onStop()
                mapViewStarted = false
            }
        }

        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> startMapView()
                    Lifecycle.Event.ON_RESUME -> resumeMapView()
                    Lifecycle.Event.ON_PAUSE -> pauseMapView()
                    Lifecycle.Event.ON_STOP -> stopMapView()
                    else -> Unit
                }
            }

        lifecycle.addObserver(observer)

        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            startMapView()
        }
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            resumeMapView()
        }

        onDispose {
            lifecycle.removeObserver(observer)
            stopMapView()
            mapView.onDestroy()
        }
    }

    AndroidView(
        modifier = modifier.onSizeChanged { mapSize = it },
        factory = { mapView },
        update = {
            if (!hasRequestedMap) {
                hasRequestedMap = true
                mapView.getMapAsync { map ->
                    mapLibreMap = map
                    map.uiSettings.setAllGesturesEnabled(latestIsInteractive)
                    map.addOnMapClickListener { latLng ->
                        if (!currentAllowRoadSelection) {
                            val screenPoint = map.projection.toScreenLocation(latLng)
                            map.selectRouteAt(
                                point = screenPoint,
                                touchRadius = ROUTE_TOUCH_RADIUS_DP * mapView.resources.displayMetrics.density,
                                onRouteClick = currentOnRouteClick,
                            ) ||
                                map.selectCountryAt(screenPoint, currentOnCountryClick)
                        } else {
                            val screenPoint: PointF =
                                map.projection.toScreenLocation(latLng)
                            val feature =
                                roadLayerIds
                                    .takeIf { it.isNotEmpty() }
                                    ?.let { ids ->
                                        map.queryRenderedFeatures(screenPoint, *ids)
                                    }?.firstOrNull { rendered ->
                                        val geometry = rendered.geometry()
                                        val featureClass = rendered.getStringProperty("class")
                                        (geometry is LineString || geometry is MultiLineString) &&
                                            featureClass != "rail" &&
                                            featureClass != "transit"
                                    }

                            val selectedPoint =
                                if (feature == null) {
                                    null
                                } else {
                                    GeoPoint(latLng.latitude, latLng.longitude)
                                }
                            currentOnSelectedRoadChange(feature, selectedPoint)
                            feature != null
                        }
                    }
                    map.addOnCameraMoveStartedListener { reason ->
                        if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                            currentOnFollowingRouteChange(false)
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
                                    tilt = position.tilt,
                                ),
                            )
                        }
                    }
                }
            }
        },
    )

    LaunchedEffect(mapLibreMap, styleUri) {
        val map = mapLibreMap ?: return@LaunchedEffect
        val cameraBeforeStyleChange = map.cameraPosition
        val restoreCameraAfterStyleChange = hasInitializedCamera

        loadedStyle = null
        roadLayerIds = emptyArray()
        selectedRoadSource = null
        overlayIds = emptyList()

        map.setStyle(styleUri) { style ->
            roadLayerIds =
                style.layers
                    .filterIsInstance<LineLayer>()
                    .filter { it.sourceLayer == "transportation" }
                    .map { it.id }
                    .toTypedArray()

            val source =
                GeoJsonSource(
                    SELECTED_ROAD_SOURCE_ID,
                    FeatureCollection.fromFeatures(emptyArray()),
                )
            style.addSource(source)
            style.addLayer(
                LineLayer(
                    SELECTED_ROAD_LAYER_ID,
                    SELECTED_ROAD_SOURCE_ID,
                ).withProperties(
                    PropertyFactory.lineColor("#00B7FF"),
                    PropertyFactory.lineWidth(7f),
                    PropertyFactory.lineOpacity(0.9f),
                    PropertyFactory.lineCap("round"),
                    PropertyFactory.lineJoin("round"),
                ),
            )
            selectedRoadSource = source

            if (restoreCameraAfterStyleChange) {
                map.cameraPosition = cameraBeforeStyleChange
            } else {
                val startingCamera =
                    latestInitialCamera
                        ?: latestCameraTarget?.let {
                            TripMapCamera(
                                it.latitude,
                                it.longitude,
                                latestCameraZoom,
                            )
                        }
                        ?: TripMapCamera(51.5, 19.0, 5.2)

                map.cameraPosition = startingCamera.toCameraPosition()
                hasInitializedCamera = true
            }

            loadedStyle = style
        }
    }

    LaunchedEffect(mapLibreMap, isInteractive) {
        mapLibreMap?.uiSettings?.setAllGesturesEnabled(isInteractive)
    }

    LaunchedEffect(selectedRoad, selectedRoadSource) {
        val source = selectedRoadSource ?: return@LaunchedEffect
        val features: Array<Feature> =
            if (selectedRoad == null) {
                emptyArray()
            } else {
                arrayOf(requireNotNull(selectedRoad))
            }
        source.setGeoJson(FeatureCollection.fromFeatures(features))
    }

    val countryFeatures = remember(countries) { countries.toCountryFeatures() }
    val latestHighlightedCountryCode by rememberUpdatedState(highlightedCountryCode)

    LaunchedEffect(loadedStyle, countryFeatures) {
        val style = loadedStyle ?: return@LaunchedEffect
        val source = style.getSourceAs<GeoJsonSource>(COUNTRY_SOURCE_ID)

        if (source != null) {
            source.setGeoJson(countryFeatures)
            return@LaunchedEffect
        }
        if (countries.isEmpty()) return@LaunchedEffect

        style.addSource(GeoJsonSource(COUNTRY_SOURCE_ID, countryFeatures))
        val belowLayerId =
            style.layers
                .firstOrNull {
                    it is SymbolLayer ||
                        it.id == SELECTED_ROAD_LAYER_ID ||
                        it.id.startsWith(OVERLAY_ID_PREFIX) ||
                        it.id.startsWith(ROUTE_LAYER_ID_PREFIX)
                }?.id
        createCountryLayers(latestHighlightedCountryCode).forEach { layer ->
            if (belowLayerId == null) style.addLayer(layer) else style.addLayerBelow(layer, belowLayerId)
        }
    }

    LaunchedEffect(loadedStyle, highlightedCountryCode) {
        loadedStyle?.showHighlightedCountry(highlightedCountryCode)
    }

    val routeBadgeImages = rememberRouteBadgeImages(polylines)

    LaunchedEffect(mapLibreMap, loadedStyle, polylines, markers, polygons, routeBadgeImages) {
        val map = mapLibreMap ?: return@LaunchedEffect
        val style = loadedStyle ?: return@LaunchedEffect

        val newOverlayIds = mutableListOf<Pair<String, String>>()

        fun upsertSource(
            sourceId: String,
            data: FeatureCollection,
        ) {
            val source = style.getSourceAs<GeoJsonSource>(sourceId)
            if (source == null) {
                style.addSource(GeoJsonSource(sourceId, data))
            } else {
                source.setGeoJson(data)
            }
        }

        fun addLayerInOverlayOrder(
            layerId: String,
            layer: Layer,
        ) {
            val markerPrefix = OVERLAY_ID_PREFIX + "-marker-layer-"
            val belowLayerId =
                when {
                    layerId.startsWith(OVERLAY_ID_PREFIX + "-polygon-layer-") ->
                        style.layers
                            .firstOrNull {
                                it.id.startsWith(ROUTE_LAYER_ID_PREFIX) || it.id.startsWith(markerPrefix)
                            }?.id

                    layerId.startsWith(ROUTE_LAYER_ID_PREFIX) ->
                        style.layers.firstOrNull { it.id.startsWith(markerPrefix) }?.id

                    else -> null
                }
            if (belowLayerId == null) {
                style.addLayer(layer)
            } else {
                style.addLayerBelow(layer, belowLayerId)
            }
        }

        polygons.forEachIndexed { index, polygon ->
            if (
                polygon.points.size < 3 ||
                polygon.points.any { !it.isValidForMap() }
            ) {
                Log.e("TripMap", "Skipping polygon with invalid or insufficient points.")
                return@forEachIndexed
            }

            val ring = polygon.points.map { it.toMapLibrePoint() }.toMutableList()
            if (ring.size >= 3 && ring.first() != ring.last()) ring += ring.first()
            if (ring.size < 4) return@forEachIndexed

            val sourceId = "$OVERLAY_ID_PREFIX-polygon-source-$index"
            val layerId = "$OVERLAY_ID_PREFIX-polygon-layer-$index"
            val data =
                FeatureCollection.fromFeatures(
                    arrayOf(Feature.fromGeometry(Polygon.fromLngLats(listOf(ring)))),
                )
            upsertSource(sourceId, data)

            val existingLayer = style.getLayer(layerId)
            if (existingLayer is FillLayer) {
                existingLayer.setProperties(
                    PropertyFactory.fillColor(polygon.fillColor),
                    PropertyFactory.fillOpacity(polygon.fillOpacity),
                    PropertyFactory.fillOutlineColor(polygon.outlineColor),
                )
            } else {
                if (existingLayer != null) style.removeLayer(existingLayer)
                addLayerInOverlayOrder(
                    layerId,
                    FillLayer(layerId, sourceId).withProperties(
                        PropertyFactory.fillColor(polygon.fillColor),
                        PropertyFactory.fillOpacity(polygon.fillOpacity),
                        PropertyFactory.fillOutlineColor(polygon.outlineColor),
                    ),
                )
            }
            newOverlayIds += layerId to sourceId
        }

        val drawablePolylines =
            polylines.filter { line ->
                val isDrawable =
                    line.points.size >= 2 && line.points.all { it.isValidForMap() }

                if (!isDrawable && line.points.isNotEmpty()) {
                    Log.e("TripMap", "Skipping polyline with invalid or insufficient points.")
                }

                isDrawable
            }

        style.addMissingImages(routeBadgeImages)
        upsertSource(ROUTE_SOURCE_ID, drawablePolylines.toRouteFeatures())

        if (style.getLayer(ROUTE_ICON_LAYER_ID) == null) {
            createRouteLayers().forEach { addLayerInOverlayOrder(it.id, it) }
        }

        markers.forEachIndexed { index, marker ->
            if (!marker.point.isValidForMap()) {
                Log.e("TripMap", "Skipping marker with an invalid coordinate.")
                return@forEachIndexed
            }

            val sourceId = "$OVERLAY_ID_PREFIX-marker-source-$index"
            val layerId = "$OVERLAY_ID_PREFIX-marker-layer-$index"
            val data =
                FeatureCollection.fromFeatures(
                    arrayOf(Feature.fromGeometry(marker.point.toMapLibrePoint())),
                )
            upsertSource(sourceId, data)

            val existingLayer = style.getLayer(layerId)
            if (existingLayer is CircleLayer) {
                existingLayer.setProperties(
                    PropertyFactory.circleColor(marker.color),
                    PropertyFactory.circleRadius(marker.radius),
                    PropertyFactory.circleStrokeColor(marker.strokeColor),
                    PropertyFactory.circleStrokeWidth(2f),
                )
            } else {
                if (existingLayer != null) style.removeLayer(existingLayer)
                addLayerInOverlayOrder(
                    layerId,
                    CircleLayer(layerId, sourceId).withProperties(
                        PropertyFactory.circleColor(marker.color),
                        PropertyFactory.circleRadius(marker.radius),
                        PropertyFactory.circleStrokeColor(marker.strokeColor),
                        PropertyFactory.circleStrokeWidth(2f),
                    ),
                )
            }
            newOverlayIds += layerId to sourceId
        }
        overlayIds.filterNot { it in newOverlayIds }.forEach { (layerId, sourceId) ->
            if (style.getLayer(layerId) != null) style.removeLayer(layerId)
            if (style.getSource(sourceId) != null) style.removeSource(sourceId)
        }
        overlayIds = newOverlayIds
    }

    LaunchedEffect(mapLibreMap, loadedStyle, fitPointSet, cameraTarget) {
        val map = mapLibreMap ?: return@LaunchedEffect
        if (loadedStyle == null) return@LaunchedEffect

        val pointsChanged = lastFitPoints != fitPointSet

        if (!hasObservedInitialFit) {
            hasObservedInitialFit = true
            lastFitPoints = fitPointSet

            if ((initialCameraAtMount == null || latestIsFollowingRoute) && cameraTarget == null) {
                fitRoute(map)
            }

            return@LaunchedEffect
        }

        if (!pointsChanged) return@LaunchedEffect

        val hadNoRoute = lastFitPoints.isNullOrEmpty()
        lastFitPoints = fitPointSet

        if ((latestIsFollowingRoute || hadNoRoute) && cameraTarget == null && latestFocusedRouteIds.isEmpty()) {
            fitRoute(map)
        }
    }

    LaunchedEffect(mapLibreMap, loadedStyle, mapSize, topInsetPx) {
        val map = mapLibreMap ?: return@LaunchedEffect
        if (loadedStyle == null || !hasObservedInitialFit) return@LaunchedEffect
        if (mapSize == IntSize.Zero || (mapSize to topInsetPx) == fittedLayout) return@LaunchedEffect

        if (latestIsFollowingRoute && latestCameraTarget == null && latestFocusedRouteIds.isEmpty()) {
            fitRoute(map)
        }
    }

    LaunchedEffect(fitRouteRequest) {
        val map = mapLibreMap ?: return@LaunchedEffect
        if (loadedStyle == null || fitRouteRequest == 0) return@LaunchedEffect

        fitRoute(map)
    }

    LaunchedEffect(mapLibreMap, loadedStyle, focusedRouteIds, focusBottomInsetPx, mapSize, topInsetPx) {
        val map = mapLibreMap ?: return@LaunchedEffect
        if (loadedStyle == null || !hasObservedInitialFit) return@LaunchedEffect

        if (focusedRouteIds.isEmpty()) {
            if (shownFocusedRouteIds.isNotEmpty()) {
                shownFocusedRouteIds = emptySet()
                fitRoute(map)
            }
            return@LaunchedEffect
        }

        val focusedPoints =
            polylines
                .filter { it.id in focusedRouteIds }
                .flatMap { it.points }
                .takeIf { it.isNotEmpty() }
                ?: return@LaunchedEffect

        shownFocusedRouteIds = focusedRouteIds
        fitMapToPoints(
            mapView = mapView,
            map = map,
            points = focusedPoints,
            topInsetPx = topInsetPx,
            bottomInsetPx = focusBottomInsetPx.coerceIn(0, (mapSize.height * MAX_FOCUS_INSET_RATIO).roundToInt()),
        )
    }

    LaunchedEffect(mapLibreMap, loadedStyle, cameraTarget, cameraZoom) {
        val map = mapLibreMap ?: return@LaunchedEffect
        if (loadedStyle == null) return@LaunchedEffect

        val target = cameraTarget

        if (target == null) {
            appliedCameraTarget = null
            appliedCameraZoom = cameraZoom
            return@LaunchedEffect
        }

        if (
            appliedCameraTarget == target &&
            appliedCameraZoom == cameraZoom
        ) {
            return@LaunchedEffect
        }

        if (
            !target.latitude.isFinite() ||
            target.latitude !in -90.0..90.0 ||
            !target.longitude.isFinite() ||
            target.longitude !in -180.0..180.0
        ) {
            Log.e("TripMap", "Cannot move the camera to invalid target $target.")
            return@LaunchedEffect
        }

        appliedCameraTarget = target
        appliedCameraZoom = cameraZoom

        map.animateCamera(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition
                    .Builder()
                    .target(LatLng(target.latitude, target.longitude))
                    .zoom(cameraZoom)
                    .build(),
            ),
            450,
        )
    }
}

private fun fitMapToPoints(
    mapView: MapView,
    map: MapLibreMap,
    points: List<GeoPoint>,
    topInsetPx: Int = 0,
    bottomInsetPx: Int = 0,
) {
    if (points.isEmpty()) return

    val invalidPoint =
        points.firstOrNull {
            !it.latitude.isFinite() ||
                it.latitude !in -90.0..90.0 ||
                !it.longitude.isFinite() ||
                it.longitude !in -180.0..180.0
        }

    if (invalidPoint != null) {
        Log.e(
            "TripMap",
            "Cannot fit the camera: invalid coordinate $invalidPoint.",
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
                    11.0,
                ),
                350,
            )
        } catch (exception: RuntimeException) {
            Log.e("TripMap", "Failed to move the camera to a point.", exception)
        }

        return
    }

    val bounds = GeoBounds.of(uniquePoints) ?: return
    val padding = (ROUTE_FIT_PADDING_DP * mapView.resources.displayMetrics.density).roundToInt()

    mapView.post {
        try {
            map.animateCamera(
                CameraUpdateFactory.newLatLngBounds(
                    LatLngBounds.from(bounds.north, bounds.east, bounds.south, bounds.west),
                    padding,
                    padding + topInsetPx,
                    padding,
                    padding + bottomInsetPx,
                ),
                350,
            )
        } catch (exception: RuntimeException) {
            Log.e("TripMap", "Failed to animate the camera to bounds.", exception)
        }
    }
}

private fun MapLibreMap.selectRouteAt(
    point: PointF,
    touchRadius: Float,
    onRouteClick: ((String) -> Unit)?,
): Boolean {
    if (onRouteClick == null) return false

    val routeLayerIds =
        style
            ?.layers
            ?.map { it.id }
            ?.filter { it.startsWith(ROUTE_LAYER_ID_PREFIX) }
            ?.toTypedArray()
            ?.takeIf { it.isNotEmpty() }
            ?: return false

    val routeId =
        listOf(0f, touchRadius / 2, touchRadius).firstNotNullOfOrNull { radius ->
            val features =
                if (radius == 0f) {
                    queryRenderedFeatures(point, *routeLayerIds)
                } else {
                    queryRenderedFeatures(
                        RectF(point.x - radius, point.y - radius, point.x + radius, point.y + radius),
                        *routeLayerIds,
                    )
                }
            features.firstNotNullOfOrNull { feature ->
                feature.takeIf { it.hasProperty(ROUTE_ID_PROPERTY) }?.getStringProperty(ROUTE_ID_PROPERTY)
            }
        } ?: return false

    onRouteClick(routeId)
    return true
}

internal fun GeoPoint.toMapLibrePoint(): Point = Point.fromLngLat(longitude, latitude)

private fun routeFitPoints(
    polylines: List<TripMapPolyline>,
    markers: List<TripMapMarker>,
    polygons: List<TripMapPolygon>,
): List<GeoPoint> = polylines.flatMap { it.points } + markers.map { it.point } + polygons.flatMap { it.points }

private fun GeoPoint.isValidForMap(): Boolean =
    latitude.isFinite() &&
        latitude in -90.0..90.0 &&
        longitude.isFinite() &&
        longitude in -180.0..180.0

private fun TripMapCamera.toCameraPosition(): CameraPosition =
    CameraPosition
        .Builder()
        .target(LatLng(latitude, longitude))
        .zoom(zoom)
        .bearing(bearing)
        .tilt(tilt)
        .build()
