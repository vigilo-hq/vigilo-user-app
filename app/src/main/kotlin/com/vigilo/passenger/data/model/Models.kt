package com.vigilo.passenger.data.model

import kotlinx.serialization.Serializable

@Serializable
data class CameraFeed(
    val camId: String,
    val name: String,
    val zone: String = "Station Concourse",
    val stationName: String = "Vigilo Station Hub",
    val lat: Double? = null,
    val lon: Double? = null,
    val floor: String = "Level 1 - Concourse",
    val active: Boolean = true,
    val isPublic: Boolean = true,
    val isCrowd: Boolean = false,
    val crowdProbability: Float = 0.0f,
    val personCount: Int = 0,
    val densityPerMegapixel: Float = 0.0f,
    val denseClustersCount: Int = 0,
    val gatheringsCount: Int = 0,
    val streamUrl: String = "",
    val mjpegUrl: String = "",
    val streamToken: String? = null,
    val distanceMeters: Double? = null,
    val fps: Float = 0.0f,
    val status: String = "ONLINE"
)

@Serializable
data class NearestCameraResult(
    val matched: Boolean,
    val distanceMeters: Double? = null,
    val camId: String? = null,
    val name: String? = null,
    val zone: String? = null,
    val stationName: String? = null,
    val streamUrl: String? = null,
    val mjpegUrl: String? = null,
    val streamToken: String? = null,
    val lat: Double? = null,
    val lon: Double? = null,
    val personCount: Int? = null,
    val crowdProbability: Float? = null,
    val isCrowd: Boolean? = null,
    val densityPerMegapixel: Float? = null,
    val denseClustersCount: Int? = null,
    val gatheringsCount: Int? = null
)

@Serializable
data class StationOverview(
    val stationName: String = "Vigilo Station Hub",
    val status: String = "OPERATIONAL",
    val totalPedestrians: Int = 0,
    val onlineCameras: Int = 0,
    val totalCameras: Int = 0,
    val activeSurges: Int = 0,
    val highestDensityZone: String = "Normal Flow",
    val surgeAlerts: List<SurgeAlert> = emptyList()
)

@Serializable
data class SurgeAlert(
    val level: String = "ELEVATED",
    val message: String = "",
    val zone: String = "",
    val peopleCount: Int = 0,
    val densityPerMegapixel: Float = 0.0f
)

data class PassengerCoordinates(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float = 0f,
    val timestamp: Long = System.currentTimeMillis()
)

enum class CrowdRiskLevel {
    SAFE,
    ELEVATED,
    CRITICAL
}

fun Float.toRiskLevel(): CrowdRiskLevel = when {
    this >= 0.65f -> CrowdRiskLevel.CRITICAL
    this >= 0.40f -> CrowdRiskLevel.ELEVATED
    else -> CrowdRiskLevel.SAFE
}
