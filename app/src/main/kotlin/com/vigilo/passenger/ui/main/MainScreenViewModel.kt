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
        // If nearest hasn't been scanned yet, do so automatically
        if (_nearestResult.value == null) {
            scanNearest()
        }
    }

    fun scanNearest() {
        val coords = _userLocation.value ?: return
        viewModelScope.launch {
            val result = apiClient.getNearestCamera(coords.latitude, coords.longitude, _selectedCamera.value?.camId)
            if (result != null) {
                _nearestResult.value = result
            }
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
            val fetchedCameras = apiClient.getCameras()
            _cameras.value = fetchedCameras

            // Maintain current selection if still present, or pick first online camera
            if (_selectedCamera.value == null && fetchedCameras.isNotEmpty()) {
                val firstActive = fetchedCameras.firstOrNull { it.active } ?: fetchedCameras.first()
                _selectedCamera.value = firstActive
            } else if (_selectedCamera.value != null) {
                val updated = fetchedCameras.find { it.camId == _selectedCamera.value?.camId }
                if (updated != null) {
                    _selectedCamera.value = updated
                }
            }

            val fetchedOverview = apiClient.getOverview()
            _overview.value = fetchedOverview
        }
    }

    private fun startPeriodicSync() {
        viewModelScope.launch {
            while (isActive) {
                delay(5000L) // Poll every 5s for crowd telemetry updates
                val fetchedCameras = apiClient.getCameras()
                if (fetchedCameras.isNotEmpty()) {
                    _cameras.value = fetchedCameras
                    val currentId = _selectedCamera.value?.camId
                    if (currentId != null) {
                        fetchedCameras.find { it.camId == currentId }?.let {
                            _selectedCamera.value = it
                        }
                    }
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
                val activeCamId = _selectedCamera.value?.camId
                if (!activeCamId.isNullOrBlank()) {
                    apiClient.sendHeartbeat(activeCamId)
                }
            }
        }
    }
}
