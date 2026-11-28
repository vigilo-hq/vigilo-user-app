package com.vigilo.passenger.ui.radar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vigilo.passenger.data.model.CameraFeed
import com.vigilo.passenger.data.model.PassengerCoordinates
import com.vigilo.passenger.ui.components.CrowdDynamicsCard
import com.vigilo.passenger.ui.components.MjpegVideoPlayer
import com.vigilo.passenger.ui.theme.*

@Composable
fun RadarScreen(
    cameras: List<CameraFeed>,
    selectedCamera: CameraFeed?,
    onSelectCamera: (CameraFeed) -> Unit,
    onRefresh: () -> Unit,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
    userLocation: PassengerCoordinates? = null,
    isOutOfRange: Boolean = false
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // URBAN / ROAD STATUS HEADER (Refresh Button guaranteed unclipped)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Text(
                    text = "URBAN PEDESTRIAN & ROAD RADAR",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = selectedCamera?.stationName ?: if (isOutOfRange) "No Nearby Facility" else "Central Urban & Pedestrian Hub",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 20.sp
                )
            }

            // Visible, circular, unclipped refresh button
            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        CircleShape
                    )
            ) {
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = "Refresh telemetry",
                    tint = if (isRefreshing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // QUICK CAMERA SELECTION PILLS (Super Rounded: 20dp)
        if (cameras.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(cameras) { camera ->
                    val isSelected = camera.camId == selectedCamera?.camId
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainer
                            )
                            .border(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                RoundedCornerShape(20.dp)
                            )
                            .clickable { onSelectCamera(camera) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (camera.active) VigiloSurgeNormal else VigiloStandby)
                            )
                            Text(
                                text = camera.name,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // PRIMARY LIVE VIDEO FEED CONTAINER (Rounded 24dp - Geofence Gated)
        if (selectedCamera != null) {
            MjpegVideoPlayer(
                streamUrl = selectedCamera.streamUrl,
                cameraName = selectedCamera.name,
                zone = selectedCamera.zone,
                isSuspended = !selectedCamera.active || selectedCamera.status == "STANDBY",
                peopleCount = selectedCamera.personCount,
                isCrowd = selectedCamera.isCrowd,
                onRefresh = onRefresh
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                if (userLocation == null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "ACQUIRING GPS FIX...",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Location verification required to discover local street feeds.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.LocationOff,
                            contentDescription = null,
                            tint = VigiloStandby,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "OUT OF GEOFENCE RANGE",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Camera feeds are strictly restricted to nearby pedestrians (≤500m) for privacy. No active feeds are within range of your location.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            lineHeight = 14.sp
                        )
                        Text(
                            text = String.format("GPS: %.4f, %.4f", userLocation.latitude, userLocation.longitude),
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // CROWD DYNAMICS TELEMETRY CARD
        CrowdDynamicsCard(
            personCount = selectedCamera?.personCount ?: 0,
            densityPerMegapixel = selectedCamera?.densityPerMegapixel ?: 0f,
            denseClustersCount = selectedCamera?.denseClustersCount ?: 0,
            gatheringsCount = selectedCamera?.gatheringsCount ?: 0,
            crowdProbability = selectedCamera?.crowdProbability ?: 0f,
            fps = selectedCamera?.fps ?: 0f
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}
