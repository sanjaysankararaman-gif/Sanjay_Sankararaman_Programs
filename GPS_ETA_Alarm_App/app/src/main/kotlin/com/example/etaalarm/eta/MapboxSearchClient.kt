package com.example.etaalarm.eta

import android.util.Log
import com.example.etaalarm.BuildConfig
import com.google.openlocationcode.OpenLocationCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class DestinationSuggestion(
    val title: String,
    val subtitle: String,
    val lat: Double? = null,
    val lng: Double? = null,
    val distanceMeters: Double? = null,
    val isSaved: Boolean = false,
    val isPlusCode: Boolean = false,
    val mapboxId: String? = null,
    val isGeocode: Boolean = false,
    val score: Double = 0.0,
)

object MapboxSearchClient {
    private const val TAG = "MapboxSearch"
    private const val BASE_URL = "https://api.mapbox.com"

    fun plusCodeSuggestion(query: String, nearLat: Double?, nearLng: Double?): DestinationSuggestion? {
        val codeText = query.trim().uppercase(java.util.Locale.ROOT)
        if (!codeText.contains('+') || !OpenLocationCode.isValidCode(codeText)) return null
        return try {
            val inputCode = OpenLocationCode(codeText)
            val fullCode = when {
                inputCode.isFull -> inputCode
                nearLat != null && nearLng != null && nearLat.isFinite() && nearLng.isFinite() -> inputCode.recover(nearLat, nearLng)
                else -> return null
            }
            val center = fullCode.decode()
            DestinationSuggestion(
                title = codeText,
                subtitle = "Plus Code location",
                lat = center.centerLatitude,
                lng = center.centerLongitude,
                isPlusCode = true,
            )
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    suspend fun suggest(
        query: String,
        sessionToken: String,
        nearLat: Double?,
        nearLng: Double?,
    ): List<DestinationSuggestion> = withContext(Dispatchers.IO) {
        val token = BuildConfig.MAPBOX_ACCESS_TOKEN
        val trimmed = query.trim().take(256)
        if (token.isBlank() || trimmed.length < 2) return@withContext emptyList()
        val proximity = if (nearLat != null && nearLng != null && nearLat.isFinite() && nearLng.isFinite()) {
            "&proximity=$nearLng,$nearLat"
        } else ""
        val url = "$BASE_URL/search/searchbox/v1/suggest" +
            "?q=${encode(trimmed)}&session_token=${encode(sessionToken)}" +
            "&access_token=${encode(token)}&language=en&limit=8$proximity"
        val body = httpGet(url) ?: return@withContext emptyList()
        try {
            val items = JSONObject(body).optJSONArray("suggestions") ?: return@withContext emptyList()
            buildList {
                for (index in 0 until items.length()) {
                    val item = items.optJSONObject(index) ?: continue
                    val id = item.optString("mapbox_id").takeIf(String::isNotBlank) ?: continue
                    val title = item.optString("name_preferred").ifBlank { item.optString("name") }
                    if (title.isBlank()) continue
                    val subtitle = item.optString("full_address").ifBlank { item.optString("place_formatted") }
                    val distance = item.optDouble("distance", Double.NaN).takeIf(Double::isFinite)
                    add(DestinationSuggestion(title, subtitle, distanceMeters = distance, mapboxId = id))
                }
            }
        } catch (exception: Exception) {
            Log.e(TAG, "Could not parse Mapbox suggestions: ${exception.message}", exception)
            emptyList()
        }
    }

    suspend fun retrieve(mapboxId: String, sessionToken: String): DestinationSuggestion? = withContext(Dispatchers.IO) {
        val token = BuildConfig.MAPBOX_ACCESS_TOKEN
        if (token.isBlank()) return@withContext null
        val url = "$BASE_URL/search/searchbox/v1/retrieve/${encode(mapboxId)}" +
            "?session_token=${encode(sessionToken)}&access_token=${encode(token)}&language=en"
        val body = httpGet(url) ?: return@withContext null
        try {
            val feature = JSONObject(body).optJSONArray("features")?.optJSONObject(0) ?: return@withContext null
            val coordinates = feature.optJSONObject("geometry")?.optJSONArray("coordinates") ?: return@withContext null
            if (coordinates.length() < 2) return@withContext null
            val properties = feature.optJSONObject("properties") ?: JSONObject()
            val title = properties.optString("name").ifBlank { properties.optString("full_address") }
            val subtitle = properties.optString("full_address").ifBlank { properties.optString("place_formatted") }
            DestinationSuggestion(title, subtitle, lat = coordinates.optDouble(1), lng = coordinates.optDouble(0))
        } catch (exception: Exception) {
            Log.e(TAG, "Could not parse Mapbox place details: ${exception.message}", exception)
            null
        }
    }

    /** Address/geography autocomplete with permanent results, since reminders retain a destination. */
    suspend fun geocode(
        query: String,
        nearLat: Double?,
        nearLng: Double?,
        permanent: Boolean = false,
    ): List<DestinationSuggestion> = withContext(Dispatchers.IO) {
        val token = BuildConfig.MAPBOX_ACCESS_TOKEN
        val trimmed = query.trim().take(256)
        if (token.isBlank() || trimmed.length < 2) return@withContext emptyList()
        val proximity = if (nearLat != null && nearLng != null && nearLat.isFinite() && nearLng.isFinite()) {
            "&proximity=$nearLng,$nearLat"
        } else ""
        val url = "$BASE_URL/search/geocode/v6/forward" +
            "?q=${encode(trimmed)}&autocomplete=true&country=IN&language=en&limit=8&permanent=$permanent" +
            "&access_token=${encode(token)}$proximity"
        val body = httpGet(url) ?: return@withContext emptyList()
        try {
            val features = JSONObject(body).optJSONArray("features") ?: return@withContext emptyList()
            buildList {
                for (index in 0 until features.length()) {
                    val feature = features.optJSONObject(index) ?: continue
                    val coordinates = feature.optJSONObject("geometry")?.optJSONArray("coordinates") ?: continue
                    if (coordinates.length() < 2) continue
                    val properties = feature.optJSONObject("properties") ?: JSONObject()
                    val title = properties.optString("name").ifBlank { properties.optString("full_address") }
                    if (title.isBlank()) continue
                    val subtitle = properties.optString("full_address").ifBlank { properties.optString("place_formatted") }
                    add(DestinationSuggestion(title, subtitle, lat = coordinates.optDouble(1), lng = coordinates.optDouble(0), isGeocode = true))
                }
            }
        } catch (exception: Exception) {
            Log.e(TAG, "Could not parse Mapbox geocoding results: ${exception.message}", exception)
            emptyList()
        }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun httpGet(url: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.let { BufferedReader(InputStreamReader(it)).use(BufferedReader::readText) }.orEmpty()
            if (code !in 200..299) {
                Log.e(TAG, "Mapbox API error HTTP $code: $body")
                null
            } else body
        } catch (exception: Exception) {
            Log.e(TAG, "Mapbox request failed: ${exception.message}", exception)
            null
        } finally {
            connection?.disconnect()
        }
    }
}
