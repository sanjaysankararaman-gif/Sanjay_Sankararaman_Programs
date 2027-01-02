package com.example.etaalarm.eta

import android.util.Log
import com.google.openlocationcode.OpenLocationCode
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
    val distanceMeters: Double? = null,
    val isSaved: Boolean = false,
    val isPlusCode: Boolean = false,
    val score: Double = 0.0,
    val resultType: String = "",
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

    /** Resolves full Plus Codes offline and short codes relative to the chosen map location. */
    fun plusCodeSuggestion(query: String, nearLat: Double?, nearLng: Double?): TomTomPlaceSuggestion? {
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
            TomTomPlaceSuggestion(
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
        typeahead: Boolean = true,
        idxSet: String? = null,
    ): List<TomTomPlaceSuggestion> =
        withContext(Dispatchers.IO) {
            val apiKey = BuildConfig.TOMTOM_API_KEY
            val trimmed = query.trim()
            if (apiKey.isBlank() || trimmed.length < 2) return@withContext emptyList()

            val encodedQuery = URLEncoder.encode(trimmed, "UTF-8")
            val nearbyBias = if (nearLat != null && nearLng != null && nearLat.isFinite() && nearLng.isFinite()) {
                "&geobias=point:$nearLat,$nearLng"
            } else ""
            val indexFilter = idxSet?.takeIf(String::isNotBlank)?.let {
                "&idxSet=${URLEncoder.encode(it, "UTF-8")}"
            }.orEmpty()
            val urlString =
                "https://api.tomtom.com/search/2/search/$encodedQuery.json" +
                    "?key=${URLEncoder.encode(apiKey, "UTF-8")}" +
                    "&limit=$limit&typeahead=$typeahead&countrySet=IN&language=en-GB$nearbyBias$indexFilter"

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
                        val distance = item.optDouble("dist", Double.NaN).takeIf { it.isFinite() }
                        val score = item.optDouble("score", 0.0)
                        val resultType = item.optString("type")
                        if (BuildConfig.DEBUG) Log.d(TAG, "Search result: $resultType | $title | score $score")
                        add(TomTomPlaceSuggestion(title, subtitle, lat, lng, distanceMeters = distance, score = score, resultType = resultType))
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
