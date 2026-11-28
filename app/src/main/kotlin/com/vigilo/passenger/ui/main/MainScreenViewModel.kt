package com.vigilo.passenger.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vigilo.passenger.data.model.CameraFeed
import com.vigilo.passenger.data.model.NearestCameraResult
import com.vigilo.passenger.data.model.PassengerCoordinates
import com.vigilo.passenger.data.model.StationOverview
import com.vigilo.passenger.data.network.VigiloApiClient
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainScreenViewModel(
    private val apiClient: VigiloApiClient = VigiloApiClient()
) : ViewModel() {

    private val _cameras = MutableStateFlow<List<CameraFeed>>(emptyList())
    val cameras: StateFlow<List<CameraFeed>> = _cameras.asStateFlow()

    private val _selectedCamera = MutableStateFlow<CameraFeed?>(null)
    val selectedCamera: StateFlow<CameraFeed?> = _selectedCamera.asStateFlow()

    private val _nearestResult = MutableStateFlow<NearestCameraResult?>(null)
    val nearestResult: StateFlow<NearestCameraResult?> = _nearestResult.asStateFlow()

    private val _overview = MutableStateFlow(StationOverview())
    val overview: StateFlow<StationOverview> = _overview.asStateFlow()

    private val _userLocation = MutableStateFlow<PassengerCoordinates?>(null)
    val userLocation: StateFlow<PassengerCoordinates?> = _userLocation.asStateFlow()

    private val _isOutOfRange = MutableStateFlow(false)
    val isOutOfRange: StateFlow<Boolean> = _isOutOfRange.asStateFlow()

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _serverUrl = MutableStateFlow(apiClient.serverUrl)
    val serverUrl: StateFlow<String> = _serverUrl.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isPinging = MutableStateFlow(false)
    val isPinging: StateFlow<Boolean> = _isPinging.asStateFlow()

    private val _pingResult = MutableStateFlow<Pair<Boolean, Long>?>(null)
    val pingResult: StateFlow<Pair<Boolean, Long>?> = _pingResult.asStateFlow()

    init {
        loadData()
        startPeriodicSync()
        startHeartbeatLoop()
    }

    fun setTab(index: Int) {
        _selectedTab.value = index
    }

    fun selectCamera(camera: CameraFeed) {
        _selectedCamera.value = camera
    }

    fun selectCameraAndGoRadar(camera: CameraFeed) {
        _selectedCamera.value = camera
        _selectedTab.value = 0
    }

    fun updateLocation(coords: PassengerCoordinates) {
        _userLocation.value = coords
        viewModelScope.launch {
            syncNearbyCamerasAndNearest(coords)
        }
    }

    fun scanNearest() {
        val coords = _userLocation.value ?: return
        viewModelScope.launch {
            syncNearbyCamerasAndNearest(coords)
        }
    }

    fun refreshData() {
        viewModelScope.launch {
            _isRefreshing.value = true
            loadData()
            _isRefreshing.value = false
        }
    }

    fun updateServerUrl(newUrl: String) {
        apiClient.serverUrl = newUrl
        _serverUrl.value = newUrl
        refreshData()
    }

    fun testPing() {
        viewModelScope.launch {
            _isPinging.value = true
            val result = apiClient.pingServer()
            _pingResult.value = result
            _isPinging.value = false
        }
    }

    private fun loadData() {
        viewModelScope.launch {
            val loc = _userLocation.value
            if (loc != null) {
                syncNearbyCamerasAndNearest(loc)
            } else {
                // If location is not yet fixed, query overview only
                _cameras.value = emptyList()
                _selectedCamera.value = null
            }

            val fetchedOverview = apiClient.getOverview()
            _overview.value = fetchedOverview
        }
    }

    private suspend fun syncNearbyCamerasAndNearest(coords: PassengerCoordinates) {
        // Enforce 500m geofence radius querying Geo Server
        val fetchedCameras = apiClient.getCameras(coords.latitude, coords.longitude, 500f)
        _cameras.value = fetchedCameras

        if (fetchedCameras.isEmpty()) {
            _isOutOfRange.value = true
            _selectedCamera.value = null
        } else {
            _isOutOfRange.value = false
            val currentId = _selectedCamera.value?.camId
            val existing = fetchedCameras.find { it.camId == currentId }
            _selectedCamera.value = existing ?: fetchedCameras.firstOrNull { it.active } ?: fetchedCameras.first()
        }

        val nearest = apiClient.getNearestCamera(
            lat = coords.latitude,
            lon = coords.longitude,
            currentCamId = _selectedCamera.value?.camId,
            radiusM = 500f
        )
        _nearestResult.value = nearest
        if (nearest != null && nearest.matched && _selectedCamera.value == null) {
            _selectedCamera.value = fetchedCameras.find { it.camId == nearest.camId }
        }
    }

    private fun startPeriodicSync() {
        viewModelScope.launch {
            while (isActive) {
                delay(4000L) // Poll every 4s for crowd telemetry updates
                val loc = _userLocation.value
                if (loc != null) {
                    syncNearbyCamerasAndNearest(loc)
                }
                val fetchedOverview = apiClient.getOverview()
                _overview.value = fetchedOverview
            }
        }
    }

    private fun startHeartbeatLoop() {
        viewModelScope.launch {
            while (isActive) {
                delay(10000L) // Cloud keep-alive pulse every 10s
                val activeCam = _selectedCamera.value
                val loc = _userLocation.value
                if (activeCam != null) {
                    apiClient.sendHeartbeat(
                        camId = activeCam.camId,
                        lat = loc?.latitude,
                        lon = loc?.longitude,
                        token = activeCam.streamToken
                    )
                }
            }
        }
    }
}
