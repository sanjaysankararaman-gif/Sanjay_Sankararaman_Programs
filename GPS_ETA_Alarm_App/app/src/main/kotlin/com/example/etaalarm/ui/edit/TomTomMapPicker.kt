package com.example.etaalarm.ui.edit

import android.annotation.SuppressLint
import android.util.Log
import android.view.MotionEvent
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONObject

/**
 * Interactive TomTom map picker rendered inside a WebView using Leaflet + TomTom Raster Tiles.
 *
 * Using raster PNG tiles instead of WebGL avoids blank-canvas issues on Android emulators
 * and older devices, while loading faster and using less battery.
 */
@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun TomTomMapPicker(
    apiKey: String,
    lat: Double,
    lng: Double,
    onLocationPicked: (Double, Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnLocationPicked by rememberUpdatedState(onLocationPicked)
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pageLoaded by remember { mutableStateOf(false) }
    var mapError by remember { mutableStateOf<String?>(null) }

    val initialHtml = remember(apiKey) {
        buildTomTomLeafletHtml(
            apiKey = apiKey,
            initialLat = lat,
            initialLng = lng,
        )
    }

    // Keep marker synced whenever lat/lng updates from Compose (place search or manual edit)
    LaunchedEffect(lat, lng, pageLoaded) {
        if (pageLoaded) {
            webViewRef?.evaluateJavascript("window.setPin($lat, $lng);", null)
        }
    }

    Box(modifier = modifier) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(msg: ConsoleMessage): Boolean {
                        Log.d("TomTomMapPicker", "${msg.messageLevel()}: ${msg.message()}")
                        if (msg.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                            mapError = msg.message()
                        }
                        return true
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        pageLoaded = true
                        view?.evaluateJavascript("window.setPin($lat, $lng);", null)
                    }

                    override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: android.webkit.WebResourceError?) {
                        if (request?.isForMainFrame == true) mapError = error?.description?.toString() ?: "Map page failed to load"
                    }
                }

                // Prevent the parent verticalScroll from stealing map drag gestures
                setOnTouchListener { view, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                            view.parent?.requestDisallowInterceptTouchEvent(true)
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                            view.parent?.requestDisallowInterceptTouchEvent(false)
                    }
                    false
                }

                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun onMapTapped(newLat: Double, newLng: Double) {
                            post { currentOnLocationPicked(newLat, newLng) }
                        }
                    },
                    "AndroidBridge",
                )

                loadDataWithBaseURL(
                    "https://api.tomtom.com/",
                    initialHtml,
                    "text/html",
                    "UTF-8",
                    null,
                )
                webViewRef = this
            }
        },
        onRelease = { webView ->
            webView.destroy()
            webViewRef = null
        },
    )
        if (mapError != null) {
            Text(
                text = "Map load error: ${mapError}",
                modifier = Modifier.align(Alignment.BottomCenter),
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

private fun buildTomTomLeafletHtml(
    apiKey: String,
    initialLat: Double,
    initialLng: Double,
): String {
    val safeKeyJson = JSONObject.quote(apiKey)
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
          <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
          <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
          <style>
            html, body, #map { margin: 0; padding: 0; width: 100%; height: 100%; background: #eef2f5; }
            .pin-icon { background: transparent; border: none; }
          </style>
        </head>
        <body>
          <div id="map"></div>
          <script>
            var apiKey = $safeKeyJson;
            var map = L.map('map', { zoomControl: true }).setView([$initialLat, $initialLng], 14);

            L.tileLayer(
              'https://api.tomtom.com/map/1/tile/basic/main/{z}/{x}/{y}.png?key=' + encodeURIComponent(apiKey),
              {
                maxZoom: 19,
                attribution: '&copy; TomTom'
              }
            ).addTo(map);

            var pinSvg = '<svg width="32" height="42" viewBox="0 0 32 42" xmlns="http://www.w3.org/2000/svg">'
              + '<path d="M16 0C7.16 0 0 7.16 0 16c0 12 16 26 16 26s16-14 16-26C32 7.16 24.84 0 16 0z" fill="#006684"/>'
              + '<circle cx="16" cy="15" r="6" fill="#FFFFFF"/>'
              + '</svg>';

            var pinIcon = L.divIcon({
              className: 'pin-icon',
              html: pinSvg,
              iconSize: [32, 42],
              iconAnchor: [16, 42]
            });

            var marker = L.marker([$initialLat, $initialLng], { icon: pinIcon }).addTo(map);

            map.on('click', function(e) {
              var lat = e.latlng.lat;
              var lng = e.latlng.lng;
              marker.setLatLng([lat, lng]);
              if (window.AndroidBridge && window.AndroidBridge.onMapTapped) {
                window.AndroidBridge.onMapTapped(lat, lng);
              }
            });

            window.setPin = function(lat, lng) {
              if (!isFinite(lat) || !isFinite(lng)) return;
              marker.setLatLng([lat, lng]);
              map.setView([lat, lng], Math.max(map.getZoom(), 14), { animate: true });
            };

            setTimeout(function() { map.invalidateSize(); }, 250);
          </script>
        </body>
        </html>
    """.trimIndent()
}
