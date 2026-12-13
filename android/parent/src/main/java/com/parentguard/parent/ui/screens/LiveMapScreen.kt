package com.parentguard.parent.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.parentguard.shared.R as SharedR
import com.parentguard.shared.model.ChildLocationState
import com.parentguard.shared.model.SafeZone
import com.parentguard.shared.theme.CyanAccent
import com.parentguard.shared.theme.StatusAmber
import com.parentguard.shared.theme.StatusGreen
import com.parentguard.shared.theme.StatusRed
import com.parentguard.shared.theme.TextSecondary
import com.parentguard.shared.ui.GuardCard
import com.parentguard.shared.ui.GuardSecondaryButton
import com.parentguard.shared.ui.HonestConnectionBanner
import com.parentguard.shared.ui.MetricRow
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

private const val OSM_STYLE_JSON = """
{
  "version": 8,
  "sources": {
    "osm": {
      "type": "raster",
      "tiles": ["https://tile.openstreetmap.org/{z}/{x}/{y}.png"],
      "tileSize": 256,
      "attribution": "© OpenStreetMap contributors"
    }
  },
  "layers": [
    {
      "id": "osm-tiles",
      "type": "raster",
      "source": "osm",
      "minzoom": 0,
      "maxzoom": 19
    }
  ]
}
"""

@Composable
fun LiveMapScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Координаты центра Бишкека (перекрёсток Чуй / Эркиндик) до получения первого реального GPS-пакета от сервера
    var locationState by remember {
        mutableStateOf(
            ChildLocationState(
                latitude = 42.8746,
                longitude = 74.5698,
                accuracyMeters = 0f,
                updatedAtLabel = "Ожидание данных от SAPER",
                isStale = true,
                gpsEnabled = false,
                internetConnected = true,
                placeLabel = "Бишкек (центр по умолчанию)"
            )
        )
    }

    val safeZones = remember {
        listOf(
            SafeZone("home", "Дом", 42.8712, 74.5861, 150, "HOME"),
            SafeZone("school", "Школа №61 (Бишкек)", 42.8685, 74.5978, 200, "SCHOOL")
        )
    }

    val mapView = remember { MapView(context) }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "PARENT — Карта и статус",
                style = MaterialTheme.typography.headlineMedium
            )
        }

        item {
            HonestConnectionBanner(
                gpsEnabled = locationState.gpsEnabled,
                internetAvailable = locationState.internetConnected,
                lastUpdatedText = locationState.updatedAtLabel,
                gpsOkLabel = stringResource(SharedR.string.gps_active),
                gpsOffLabel = stringResource(SharedR.string.gps_disabled),
                netOkLabel = stringResource(SharedR.string.net_online),
                netOffLabel = stringResource(SharedR.string.net_offline)
            )
        }

        if (locationState.isStale || !locationState.gpsEnabled) {
            item {
                GuardCard(borderColor = StatusAmber.copy(alpha = 0.6f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOff,
                            contentDescription = null,
                            tint = StatusAmber
                        )
                        Text(
                            text = stringResource(SharedR.string.location_stale_warning),
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusAmber
                        )
                    }
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp)
                    .clip(RoundedCornerShape(18.dp))
            ) {
                AndroidView(
                    factory = {
                        mapView.apply {
                            getMapAsync { map ->
                                map.setStyle(Style.Builder().fromJson(OSM_STYLE_JSON)) {
                                    val target = LatLng(locationState.latitude, locationState.longitude)
                                    map.cameraPosition = CameraPosition.Builder()
                                        .target(target)
                                        .zoom(13.0)
                                        .build()
                                    map.addMarker(
                                        MarkerOptions()
                                            .position(target)
                                            .title("Ребёнок (SAPER)")
                                            .snippet(locationState.placeLabel)
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        item {
            GuardCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = CyanAccent)
                    Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                    Text("Телеметрия GPS", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(10.dp))
                MetricRow("Координаты", "${locationState.latitude}, ${locationState.longitude}")
                Spacer(modifier = Modifier.height(6.dp))
                MetricRow(
                    "Точность GPS",
                    if (locationState.accuracyMeters > 0f) "±${locationState.accuracyMeters.toInt()} м" else "Нет сигнала",
                    valueColor = if (locationState.gpsEnabled) StatusGreen else StatusRed
                )
                Spacer(modifier = Modifier.height(6.dp))
                MetricRow("Последнее обновление", locationState.updatedAtLabel)
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Безопасные зоны", style = MaterialTheme.typography.titleLarge)
            }
        }

        items(safeZones) { zone ->
            GuardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (zone.type == "HOME") Icons.Rounded.Home else Icons.Rounded.School,
                            contentDescription = null,
                            tint = CyanAccent
                        )
                        Column {
                            Text(zone.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Радиус ${zone.radiusMeters} м • ${zone.latitude}, ${zone.longitude}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        item {
            GuardSecondaryButton(
                text = "Добавить безопасную зону",
                icon = Icons.Rounded.AddLocationAlt,
                onClick = { /* Открытие редактора геозоны на карте */ }
            )
        }
    }
}
