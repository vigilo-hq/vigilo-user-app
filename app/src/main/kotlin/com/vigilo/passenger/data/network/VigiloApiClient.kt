package com.vigilo.passenger.data.network

import com.vigilo.passenger.data.model.CameraFeed
import com.vigilo.passenger.data.model.NearestCameraResult
import com.vigilo.passenger.data.model.StationOverview
import com.vigilo.passenger.data.model.SurgeAlert
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class VigiloApiClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()
) {
    var serverUrl: String = "https://vigilo-geo-server.onrender.com" // Default Geo Cloud Server

    suspend fun pingServer(): Pair<Boolean, Long> = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        val url = "$serverUrl/health"
        try {
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                Pair(resp.isSuccessful, elapsed)
            }
        } catch (e: Exception) {
            Pair(false, -1L)
        }
    }

    /**
     * Queries active public cameras within the passenger's geofence radius.
     * When lat/lon are supplied, Geo Server strictly returns cameras within radiusM (default 500m).
     */
    suspend fun getCameras(lat: Double? = null, lon: Double? = null, radiusM: Float = 500f): List<CameraFeed> = withContext(Dispatchers.IO) {
        val queryParams = mutableListOf<String>()
        if (lat != null && lon != null) {
            queryParams.add("lat=$lat")
            queryParams.add("lon=$lon")
            queryParams.add("radius_m=$radiusM")
        }
        val queryStr = if (queryParams.isNotEmpty()) "?${queryParams.joinToString("&")}" else ""

        val endpoints = listOf("$serverUrl/api/cameras$queryStr", "$serverUrl/api/geo/cameras$queryStr")
        for (url in endpoints) {
            try {
                val req = Request.Builder().url(url).build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body?.string() ?: return@use
                        return@withContext parseCamerasJson(body, lat, lon)
                    }
                }
            } catch (_: Exception) {}
        }
        emptyList()
    }

    suspend fun getOverview(): StationOverview = withContext(Dispatchers.IO) {
        val url = "$serverUrl/api/overview"
        try {
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string() ?: return@use
                    val json = JSONObject(body)
                    val alertsList = mutableListOf<SurgeAlert>()
                    val alertsArr = json.optJSONArray("surge_alerts")
                    if (alertsArr != null) {
                        for (i in 0 until alertsArr.length()) {
                            val a = alertsArr.getJSONObject(i)
                            alertsList.add(
                                SurgeAlert(
                                    level = a.optString("level", "ELEVATED"),
                                    message = a.optString("message", ""),
                                    zone = a.optString("zone", ""),
                                    peopleCount = a.optInt("people_count", 0),
                                    densityPerMegapixel = a.optDouble("density_per_megapixel", 0.0).toFloat()
                                )
                            )
                        }
                    }

                    return@withContext StationOverview(
                        stationName = json.optString("station_name", "Vigilo Station Hub"),
                        status = json.optString("status", "OPERATIONAL"),
                        totalPedestrians = json.optInt("total_people_detected", json.optInt("total_pedestrians", 0)),
                        onlineCameras = json.optInt("online_cameras", 0),
                        totalCameras = json.optInt("total_cameras", 0),
                        activeSurges = json.optInt("active_surge_alerts_count", json.optInt("active_surges", 0)),
                        highestDensityZone = json.optString("highest_density_zone", "Normal Flow"),
                        surgeAlerts = alertsList
                    )
                }
            }
        } catch (_: Exception) {}
        StationOverview()
    }

    suspend fun getNearestCamera(
        lat: Double,
        lon: Double,
        currentCamId: String? = null,
        radiusM: Float = 500f
    ): NearestCameraResult? = withContext(Dispatchers.IO) {
        val queryParams = mutableListOf("lat=$lat", "lon=$lon", "radius_m=$radiusM")
        if (!currentCamId.isNullOrBlank()) queryParams.add("current_cam_id=$currentCamId")

        val endpoints = listOf(
            "$serverUrl/api/nearest-camera?${queryParams.joinToString("&")}",
            "$serverUrl/api/geo/nearest-camera?${queryParams.joinToString("&")}"
        )

        for (url in endpoints) {
            try {
                val req = Request.Builder().url(url).build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body?.string() ?: return@use
                        val json = JSONObject(body)
                        val matched = json.optBoolean("matched", false)
                        val camId = json.optString("cam_id", "")
                        val dist = if (json.has("distance_meters")) json.optDouble("distance_meters") else null
                        val token = json.optString("stream_token", "")

                        var streamUrl = json.optString("stream_url", "").ifBlank {
                            json.optString("mjpeg_url", "").ifBlank {
                                "/api/cameras/$camId/stream"
                            }
                        }
                        if (streamUrl.startsWith("/")) {
                            streamUrl = "$serverUrl$streamUrl"
                        }

                        // Attach coordinates & token if missing
                        if (!streamUrl.contains("lat=")) {
                            val delim = if (streamUrl.contains("?")) "&" else "?"
                            streamUrl = "$streamUrl${delim}lat=$lat&lon=$lon&radius_m=500"
                        }
                        if (token.isNotBlank() && !streamUrl.contains("token=")) {
                            streamUrl = "$streamUrl&token=$token"
                        }

                        return@withContext NearestCameraResult(
                            matched = matched,
                            distanceMeters = dist,
                            camId = camId,
                            name = json.optString("name", "Camera $camId"),
                            zone = json.optString("zone", "Station Concourse"),
                            stationName = json.optString("station_name", "Vigilo Hub"),
                            streamUrl = streamUrl,
                            mjpegUrl = json.optString("mjpeg_url", streamUrl),
                            streamToken = token.ifBlank { null },
                            lat = if (json.has("lat")) json.optDouble("lat") else null,
                            lon = if (json.has("lon")) json.optDouble("lon") else null,
                            personCount = json.optInt("person_count", 0),
                            crowdProbability = json.optDouble("crowd_probability", 0.0).toFloat(),
                            isCrowd = json.optBoolean("is_crowd", false),
                            densityPerMegapixel = json.optDouble("density_per_megapixel", 0.0).toFloat(),
                            denseClustersCount = json.optInt("dense_clusters_count", 0),
                            gatheringsCount = json.optInt("gatherings_count", 0)
                        )
                    }
                }
            } catch (_: Exception) {}
        }
        null
    }

    suspend fun sendHeartbeat(
        camId: String,
        lat: Double? = null,
        lon: Double? = null,
        token: String? = null
    ) = withContext(Dispatchers.IO) {
        val queryParams = mutableListOf<String>()
        if (lat != null && lon != null) {
            queryParams.add("lat=$lat")
            queryParams.add("lon=$lon")
            queryParams.add("radius_m=500")
        }
        if (!token.isNullOrBlank()) {
            queryParams.add("token=$token")
        }
        val queryStr = if (queryParams.isNotEmpty()) "?${queryParams.joinToString("&")}" else ""

        val endpoints = listOf(
            "$serverUrl/api/cameras/$camId/heartbeat$queryStr",
            "$serverUrl/api/geo/cameras/$camId/heartbeat$queryStr"
        )
        for (url in endpoints) {
            try {
                val emptyJson = "{}".toRequestBody("application/json".toMediaType())
                val req = Request.Builder().url(url).post(emptyJson).build()
                client.newCall(req).execute().close()
                break
            } catch (_: Exception) {}
        }
    }

    private fun parseCamerasJson(body: String, userLat: Double? = null, userLon: Double? = null): List<CameraFeed> {
        val list = mutableListOf<CameraFeed>()
        try {
            val jsonArray = if (body.trim().startsWith("[")) {
                JSONArray(body)
            } else {
                JSONObject(body).optJSONArray("cameras") ?: JSONArray()
            }

            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val id = obj.optString("cam_id", obj.optString("id", "cam-$i"))
                val name = obj.optString("name", "Camera $id")
                val zone = obj.optString("zone", "Station Concourse")
                val token = obj.optString("stream_token", "")

                var streamUrl = obj.optString("stream_url", "").ifBlank {
                    obj.optString("mjpeg_url", "").ifBlank {
                        "/api/cameras/$id/stream"
                    }
                }
                if (streamUrl.startsWith("/")) {
                    streamUrl = "$serverUrl$streamUrl"
                }

                // If user coordinates are known, ensure they are passed along to streamUrl
                if (userLat != null && userLon != null && !streamUrl.contains("lat=")) {
                    val delim = if (streamUrl.contains("?")) "&" else "?"
                    streamUrl = "$streamUrl${delim}lat=$userLat&lon=$userLon&radius_m=500"
                }
                if (token.isNotBlank() && !streamUrl.contains("token=")) {
                    val delim = if (streamUrl.contains("?")) "&" else "?"
                    streamUrl = "$streamUrl${delim}token=$token"
                }

                var lat: Double? = null
                var lon: Double? = null
                if (obj.has("lat") && !obj.isNull("lat")) lat = obj.optDouble("lat")
                if (obj.has("lon") && !obj.isNull("lon")) lon = obj.optDouble("lon")

                val dist = if (obj.has("distance_meters")) obj.optDouble("distance_meters") else null

                val coordsObj = obj.optJSONObject("coordinates")
                val floor = coordsObj?.optString("floor", obj.optString("floor", "Level 1 - Concourse"))
                    ?: obj.optString("floor", "Level 1 - Concourse")

                list.add(
                    CameraFeed(
                        camId = id,
                        name = name,
                        zone = zone,
                        stationName = obj.optString("station_name", "Vigilo Hub"),
                        lat = lat,
                        lon = lon,
                        floor = floor,
                        active = obj.optBoolean("active", true),
                        isPublic = obj.optBoolean("is_public", obj.optBoolean("approved_for_public", true)),
                        isCrowd = obj.optBoolean("is_crowd", false),
                        crowdProbability = obj.optDouble("crowd_probability", 0.0).toFloat(),
                        personCount = obj.optInt("people_count", obj.optInt("person_count", 0)),
                        densityPerMegapixel = obj.optDouble("density_per_megapixel", obj.optDouble("people_per_megapixel", 0.0)).toFloat(),
                        denseClustersCount = obj.optInt("dense_clusters_count", 0),
                        gatheringsCount = obj.optInt("gatherings_count", 0),
                        streamUrl = streamUrl,
                        mjpegUrl = streamUrl,
                        streamToken = token.ifBlank { null },
                        distanceMeters = dist,
                        fps = obj.optDouble("fps", 0.0).toFloat(),
                        status = obj.optString("status", "ONLINE")
                    )
                )
            }
        } catch (_: Exception) {}
        return list
    }
}
