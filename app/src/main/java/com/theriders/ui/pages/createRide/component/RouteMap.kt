package com.theriders.ui.pages.createRide.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.theriders.R
import com.theriders.domain.model.createride.ComputedRoute
import com.theriders.domain.model.createride.GeoPoint
import com.theriders.domain.model.createride.Place
import com.theriders.ui.preview.PreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.SteelGray
import com.theriders.domain.model.createride.Polyline as EncodedPolyline

/**
 * Map with START / STOP / FINISH pins and the computed road route. Long-press drops a pin. The camera fits the
 * route (or the pins) whenever they change.
 */
@Composable
fun RouteMap(
    start: Place?,
    stops: List<Place>,
    end: Place?,
    route: ComputedRoute?,
    onLongPress: (GeoPoint) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    /** False = a still preview (no pan/zoom), e.g. inside a scrolling screen. */
    interactive: Boolean = true,
) {
    if (LocalInspectionMode.current) {
        // Google Maps can't render in Android Studio previews: show a labelled placeholder instead.
        Box(modifier.background(KuroiBlack), contentAlignment = Alignment.Center) {
            Text(contentDescription, color = SteelGray)
        }
        return
    }
    val context = LocalContext.current
    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(DEFAULT_CENTER, DEFAULT_ZOOM)
    }
    var mapLoaded by remember { mutableStateOf(false) }
    // Only auto-fit when what's on the map changed, not on every recomposition / rotation.
    var lastFitKey by rememberSaveable { mutableStateOf<String?>(null) }

    val routePoints = remember(route?.encodedPolyline) {
        route?.encodedPolyline?.let { EncodedPolyline.decode(it).map { p -> LatLng(p.lat, p.lng) } }
            .orEmpty()
    }
    val pins = listOfNotNull(start) + stops + listOfNotNull(end)
    val properties = remember {
        MapProperties(
            mapStyleOptions = MapStyleOptions.loadRawResourceStyle(
                context,
                R.raw.map_style_dark
            )
        )
    }
    val uiSettings = remember(interactive) {
        MapUiSettings(
            zoomControlsEnabled = false,
            mapToolbarEnabled = false,
            myLocationButtonEnabled = interactive,
            compassEnabled = interactive,
            scrollGesturesEnabled = interactive,
            zoomGesturesEnabled = interactive,
            rotationGesturesEnabled = interactive,
            tiltGesturesEnabled = interactive,
        )
    }

    val fitKey =
        pins.joinToString(";") { "${it.location.lat},${it.location.lng}" } + "|" + (route?.encodedPolyline?.hashCode()
            ?: 0)
    LaunchedEffect(mapLoaded, fitKey) {
        if (!mapLoaded || fitKey == lastFitKey) return@LaunchedEffect
        lastFitKey = fitKey
        val points = routePoints.ifEmpty { pins.map { LatLng(it.location.lat, it.location.lng) } }
        when {
            points.isEmpty() -> Unit
            points.size == 1 -> cameraState.animate(
                CameraUpdateFactory.newLatLngZoom(
                    points.first(),
                    SINGLE_PIN_ZOOM
                )
            )

            else -> {
                val bounds = LatLngBounds.builder().apply { points.forEach { include(it) } }.build()
                runCatching {
                    cameraState.animate(
                        CameraUpdateFactory.newLatLngBounds(
                            bounds,
                            FIT_PADDING_PX
                        )
                    )
                }
            }
        }
    }

    GoogleMap(
        modifier = modifier.semantics { this.contentDescription = contentDescription },
        cameraPositionState = cameraState,
        properties = properties,
        uiSettings = uiSettings,
        onMapLoaded = { mapLoaded = true },
        onMapLongClick = { if (interactive) onLongPress(GeoPoint(it.latitude, it.longitude)) },
    ) {
        if (routePoints.isNotEmpty()) {
            Polyline(points = routePoints, color = CyberCyan, width = 12f)
        }
        start?.let { Pin(it, BitmapDescriptorFactory.HUE_GREEN) }
        stops.forEach { Pin(it, BitmapDescriptorFactory.HUE_AZURE) }
        end?.let { Pin(it, BitmapDescriptorFactory.HUE_RED) }
    }
}

@Composable
private fun Pin(place: Place, hue: Float) {
    val position = LatLng(place.location.lat, place.location.lng)
    val state = remember(position) { MarkerState(position = position) }
    Marker(
        state = state,
        title = place.name.ifBlank { null },
        icon = BitmapDescriptorFactory.defaultMarker(hue),
    )
}

private val DEFAULT_CENTER = LatLng(20.5937, 78.9629) // India
private const val DEFAULT_ZOOM = 4f
private const val SINGLE_PIN_ZOOM = 13f
private const val FIT_PADDING_PX = 120

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RouteMapPreview() {
    TheRidersTheme {
        RouteMap(
            start = PreviewSamples.start,
            stops = listOf(PreviewSamples.stop),
            end = PreviewSamples.end,
            route = PreviewSamples.fullDraft.route,
            onLongPress = {},
            contentDescription = "Map (shown on a device)",
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp),
        )
    }
}
