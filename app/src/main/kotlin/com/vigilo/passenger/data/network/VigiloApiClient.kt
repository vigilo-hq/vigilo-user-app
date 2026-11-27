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

    suspend fun getCameras(): List<CameraFeed> = withContext(Dispatchers.IO) {
        val endpoints = listOf("$serverUrl/api/cameras", "$serverUrl/api/geo/cameras")
        for (url in endpoints) {
            try {
                val req = Request.Builder().url(url).build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body?.string() ?: return@use
                        return@withContext parseCamerasJson(body)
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

    suspend fun getNearestCamera(lat: Double, lon: Double, currentCamId: String? = null): NearestCameraResult? =
        withContext(Dispatchers.IO) {
            val queryParams = mutableListOf("lat=$lat", "lon=$lon")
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

                            val streamUrl = json.optString("stream_url", "").ifBlank {
                                json.optString("mjpeg_url", "").ifBlank {
                                    "$serverUrl/api/cameras/$camId/stream"
                                }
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

    suspend fun sendHeartbeat(camId: String) = withContext(Dispatchers.IO) {
        val endpoints = listOf(
            "$serverUrl/api/cameras/$camId/heartbeat",
            "$serverUrl/api/geo/cameras/$camId/heartbeat"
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

    private fun parseCamerasJson(body: String): List<CameraFeed> {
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
                val streamUrl = obj.optString("stream_url", "").ifBlank {
                    obj.optString("mjpeg_url", "").ifBlank {
                        "$serverUrl/api/cameras/$id/stream"
                    }
                }

                var lat: Double? = null
                var lon: Double? = null
                if (obj.has("lat") && !obj.isNull("lat")) lat = obj.optDouble("lat")
                if (obj.has("lon") && !obj.isNull("lon")) lon = obj.optDouble("lon")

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
                        fps = obj.optDouble("fps", 0.0).toFloat(),
                        status = obj.optString("status", "ONLINE")
                    )
                )
            }
        } catch (_: Exception) {}
        return list
    }
}
