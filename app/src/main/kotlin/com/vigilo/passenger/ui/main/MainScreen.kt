package com.vigilo.passenger.ui.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.vigilo.passenger.R
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vigilo.passenger.ui.directory.DirectoryScreen
import com.vigilo.passenger.ui.navigator.GpsNavigatorScreen
import com.vigilo.passenger.ui.radar.RadarScreen
import com.vigilo.passenger.ui.settings.SettingsScreen
import com.vigilo.passenger.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    viewModel: MainScreenViewModel = viewModel()
) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val cameras by viewModel.cameras.collectAsStateWithLifecycle()
    val selectedCamera by viewModel.selectedCamera.collectAsStateWithLifecycle()
    val nearestResult by viewModel.nearestResult.collectAsStateWithLifecycle()
    val overview by viewModel.overview.collectAsStateWithLifecycle()
    val userLocation by viewModel.userLocation.collectAsStateWithLifecycle()
    val serverUrl by viewModel.serverUrl.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val isPinging by viewModel.isPinging.collectAsStateWithLifecycle()
    val pingResult by viewModel.pingResult.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_vigilo_logo),
                            contentDescription = "Vigilo Logo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "VIGILO",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 16.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 2.sp,
                                maxLines = 1
                            )
                            Text(
                                text = overview.stationName.ifBlank { "Pedestrian Safety Radar" },
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    // Operational Status Pill
                    Box(
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (overview.activeSurges > 0) VigiloSurgeCritical.copy(alpha = 0.2f)
                                else VigiloSurgeNormal.copy(alpha = 0.15f)
                            )
                            .border(
                                1.dp,
                                if (overview.activeSurges > 0) VigiloSurgeCritical.copy(alpha = 0.5f)
                                else VigiloSurgeNormal.copy(alpha = 0.4f),
                                RoundedCornerShape(20.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (overview.activeSurges > 0) "SURGE ALERT" else "NORMAL FLOW",
                            color = if (overview.activeSurges > 0) VigiloSurgeCritical else VigiloSurgeNormal,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            // Truly Floating Pill Navigation Bar (54dp height with 24dp bottom clearance and elevation shadow)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, bottom = 24.dp, top = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(27.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.95f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    ),
                    shadowElevation = 10.dp,
                    tonalElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SleekNavItem(
                            selected = selectedTab == 0,
                            icon = Icons.Default.Sensors,
                            label = "Radar",
                            onClick = { viewModel.setTab(0) }
                        )
                        SleekNavItem(
                            selected = selectedTab == 1,
                            icon = Icons.Default.NearMe,
                            label = "Navigator",
                            onClick = { viewModel.setTab(1) }
                        )
                        SleekNavItem(
                            selected = selectedTab == 2,
                            icon = Icons.Default.Videocam,
                            label = "Directory",
                            onClick = { viewModel.setTab(2) }
                        )
                        SleekNavItem(
                            selected = selectedTab == 3,
                            icon = Icons.Default.Settings,
                            label = "Settings",
                            onClick = { viewModel.setTab(3) }
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (selectedTab) {
                0 -> RadarScreen(
                    cameras = cameras,
                    selectedCamera = selectedCamera,
                    onSelectCamera = { viewModel.selectCamera(it) },
                    onRefresh = { viewModel.refreshData() },
                    isRefreshing = isRefreshing
                )
                1 -> GpsNavigatorScreen(
                    currentLocation = userLocation,
                    nearestResult = nearestResult,
                    cameras = cameras,
                    onScanNearest = { viewModel.scanNearest() },
                    onSelectCameraAndGoRadar = { viewModel.selectCameraAndGoRadar(it) }
                )
                2 -> DirectoryScreen(
                    cameras = cameras,
                    selectedCamera = selectedCamera,
                    onSelectCamera = { viewModel.selectCameraAndGoRadar(it) },
                    onRefresh = { viewModel.refreshData() },
                    isRefreshing = isRefreshing
                )
                3 -> SettingsScreen(
                    currentServerUrl = serverUrl,
                    onSaveServerUrl = { viewModel.updateServerUrl(it) },
                    onTestPing = { viewModel.testPing() },
                    pingResult = pingResult,
                    isPinging = isPinging
                )
            }
        }
    }
}

@Composable
private fun SleekNavItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val animatedBg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        label = "navBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "navColor"
    )

    Box(
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(animatedBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            if (selected) {
                Text(
                    text = label,
                    color = contentColor,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
