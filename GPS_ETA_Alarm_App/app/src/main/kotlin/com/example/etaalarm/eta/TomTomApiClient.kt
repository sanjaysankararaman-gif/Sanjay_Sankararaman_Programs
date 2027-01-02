package com.example.etaalarm.eta

import android.util.Log
import com.example.etaalarm.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class TomTomPlaceSuggestion(
    val title: String,
    val subtitle: String,
    val lat: Double,
    val lng: Double,
)

/**
 * Lightweight client for TomTom APIs:
 * 1. Routing API v1 (Calculate Route) for live, traffic-aware ETA
 * 2. Search API v2 (Fuzzy Search) for picking destinations by name
 *
 * Uses built-in HttpURLConnection + org.json (like Python's requests + json).
 */
object TomTomApiClient {

    private const val TAG = "TomTomApiClient"

    /**
     * Fetches the live, traffic-aware driving ETA in minutes using TomTom Calculate Route API.
     * Returns null if TOMTOM_API_KEY is empty or the request fails.
     */
    suspend fun fetchTrafficAwareEtaMinutes(
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double,
    ): Int? = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.TOMTOM_API_KEY
        if (apiKey.isBlank()) {
            Log.w(TAG, "TOMTOM_API_KEY is empty in local.properties — skipping live TomTom ETA call.")
            return@withContext null
        }

        val urlString =
            "https://api.tomtom.com/routing/1/calculateRoute/" +
                "$originLat,$originLng:$destLat,$destLng/json" +
                "?key=${URLEncoder.encode(apiKey, "UTF-8")}" +
                "&traffic=true&travelMode=car&departAt=now"

        val body = httpGet(urlString) ?: return@withContext null
        try {
            val json = JSONObject(body)
            val routes = json.optJSONArray("routes") ?: return@withContext null
            if (routes.length() == 0) return@withContext null

            val summary = routes.getJSONObject(0).getJSONObject("summary")
            val travelTimeSeconds = summary.optLong("travelTimeInSeconds", -1L)
            if (travelTimeSeconds < 0) return@withContext null

            val delaySeconds = summary.optLong("trafficDelayInSeconds", 0L)
            val minutes = ((travelTimeSeconds + 59) / 60).toInt()
            Log.i(
                TAG,
                "Live TomTom ETA fetched: $minutes min (${travelTimeSeconds}s, traffic delay: ${delaySeconds}s)",
            )
            minutes
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse TomTom route JSON: ${e.message}", e)
            null
        }
    }

    /**
     * Searches places by name or address using TomTom Fuzzy Search API v2.
     */
    suspend fun searchPlaces(
        query: String,
        limit: Int = 8,
        nearLat: Double? = null,
        nearLng: Double? = null,
    ): List<TomTomPlaceSuggestion> =
        withContext(Dispatchers.IO) {
            val apiKey = BuildConfig.TOMTOM_API_KEY
            val trimmed = query.trim()
            if (apiKey.isBlank() || trimmed.length < 2) return@withContext emptyList()

            val encodedQuery = URLEncoder.encode(trimmed, "UTF-8")
            val nearbyBias = if (nearLat != null && nearLng != null && nearLat.isFinite() && nearLng.isFinite()) {
                "&lat=$nearLat&lon=$nearLng"
            } else ""
            val urlString =
                "https://api.tomtom.com/search/2/search/$encodedQuery.json" +
                    "?key=${URLEncoder.encode(apiKey, "UTF-8")}" +
                    "&limit=$limit&typeahead=true&language=en-IN$nearbyBias"

            val body = httpGet(urlString) ?: return@withContext emptyList()
            try {
                val results = JSONObject(body).optJSONArray("results") ?: return@withContext emptyList()
                buildList {
                    for (i in 0 until results.length()) {
                        val item = results.getJSONObject(i)
                        val position = item.optJSONObject("position") ?: continue
                        val lat = position.optDouble("lat", Double.NaN)
                        val lng = position.optDouble("lon", Double.NaN)
                        if (lat.isNaN() || lng.isNaN()) continue

                        val poiName = item.optJSONObject("poi")?.optString("name").orEmpty()
                        val freeform = item.optJSONObject("address")?.optString("freeformAddress").orEmpty()
                        val title = poiName.ifBlank { freeform.ifBlank { "Selected Place" } }
                        val subtitle = if (poiName.isNotBlank()) freeform else ""
                        add(TomTomPlaceSuggestion(title, subtitle, lat, lng))
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to parse TomTom search JSON: ${e.message}", e)
                emptyList()
            }
        }

    private fun httpGet(urlString: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.let { BufferedReader(InputStreamReader(it)).use(BufferedReader::readText) }.orEmpty()
            if (code !in 200..299) {
                Log.e(TAG, "TomTom API error HTTP $code: $body")
                null
            } else {
                body
            }
        } catch (e: Exception) {
            Log.e(TAG, "TomTom API request failed: ${e.message}", e)
            null
        } finally {
            connection?.disconnect()
        }
    }
}
