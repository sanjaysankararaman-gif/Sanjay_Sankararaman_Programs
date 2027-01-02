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

/**
 * Lightweight client for TomTom APIs:
 * Routing API v1 (Calculate Route) for live, traffic-aware ETA
 *
 * Uses built-in HttpURLConnection + org.json (like Python's requests + json).
 */
object TomTomApiClient {

    private const val TAG = "TomTomApiClient"

    data class Place(
        val name: String,
        val address: String,
        val lat: Double,
        val lng: Double,
    )

    /** Resolve a selected Mapbox suggestion through TomTom so the saved coordinates
     * come from the same provider as the map and do not depend on permanent Mapbox geocoding. */
    suspend fun resolvePlace(
        query: String,
        nearLat: Double?,
        nearLng: Double?,
    ): Place? = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.TOMTOM_API_KEY
        val cleanedQuery = query.trim().take(256)
        if (apiKey.isBlank() || cleanedQuery.length < 2) return@withContext null

        val proximity = if (nearLat != null && nearLng != null && nearLat.isFinite() && nearLng.isFinite()) {
            "&lat=$nearLat&lon=$nearLng"
        } else ""
        val encodedQuery = URLEncoder.encode(cleanedQuery, "UTF-8").replace("+", "%20")
        val url = "https://api.tomtom.com/search/2/search/$encodedQuery.json" +
            "?key=${URLEncoder.encode(apiKey, "UTF-8")}&typeahead=false&limit=5&countrySet=IN$proximity"
        val body = httpGet(url) ?: return@withContext null
        try {
            val results = JSONObject(body).optJSONArray("results") ?: return@withContext null
            if (results.length() == 0) return@withContext null
            val result = results.getJSONObject(0)
            val position = result.optJSONObject("position") ?: return@withContext null
            val lat = position.optDouble("lat", Double.NaN)
            val lng = position.optDouble("lon", Double.NaN)
            if (!lat.isFinite() || !lng.isFinite()) return@withContext null
            val poiName = result.optJSONObject("poi")?.optString("name").orEmpty()
            val address = result.optJSONObject("address")?.optString("freeformAddress").orEmpty()
            Place(poiName.ifBlank { address.ifBlank { cleanedQuery } }, address, lat, lng)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse TomTom search JSON: ${e.message}", e)
            null
        }
    }

    /**
     * Fetches a live traffic-aware ETA using TomTom Calculate Route API.
     * Returns null if TOMTOM_API_KEY is empty or the request fails.
     */
    suspend fun fetchTrafficAwareEtaMinutes(
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double,
        travelMode: String,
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
                "&traffic=true&travelMode=$travelMode&routeType=fastest&maxAlternatives=2&departAt=now"

        val body = httpGet(urlString) ?: return@withContext null
        try {
            val json = JSONObject(body)
            val routes = json.optJSONArray("routes") ?: return@withContext null
            if (routes.length() == 0) return@withContext null

            val bestSummary = (0 until routes.length())
                .mapNotNull { index -> routes.optJSONObject(index)?.optJSONObject("summary") }
                .minByOrNull { it.optLong("travelTimeInSeconds", Long.MAX_VALUE) }
                ?: return@withContext null
            val summary = bestSummary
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
