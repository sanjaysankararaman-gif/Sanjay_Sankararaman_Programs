package com.example.etaalarm.ui.edit

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import android.util.Log
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.floor
import kotlin.math.sinh

@Composable
fun TomTomMapPicker(
    apiKey: String,
    lat: Double,
    lng: Double,
    onLocationPicked: (Double, Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentOnLocationPicked = rememberUpdatedState(onLocationPicked)
    var locationRequestPending by remember { mutableStateOf(false) }
    val mapView = remember(apiKey) { TomTomTileMapView(context, apiKey) { a, b -> currentOnLocationPicked.value(a, b) } }
    val locationClient = remember(context) { LocationServices.getFusedLocationProviderClient(context) }
    val requestCurrentLocation = {
        try {
            locationClient.lastLocation
                .addOnSuccessListener { cached ->
                    if (cached != null && System.currentTimeMillis() - cached.time < 2 * 60_000L) {
                        mapView.setLocation(cached.latitude, cached.longitude)
                        currentOnLocationPicked.value(cached.latitude, cached.longitude)
                        locationRequestPending = false
                    } else {
                        val token = CancellationTokenSource()
                        locationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, token.token)
                            .addOnSuccessListener { location ->
                                locationRequestPending = false
                                if (location != null) {
                                    mapView.setLocation(location.latitude, location.longitude)
                                    currentOnLocationPicked.value(location.latitude, location.longitude)
                                } else Toast.makeText(context, "Could not get your location. Turn on Location and try again.", Toast.LENGTH_LONG).show()
                            }
                            .addOnFailureListener {
                                locationRequestPending = false
                                Toast.makeText(context, "Could not get your location. Try again outdoors.", Toast.LENGTH_LONG).show()
                            }
                    }
                }
                .addOnFailureListener {
                    val token = CancellationTokenSource()
                    locationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, token.token)
                        .addOnSuccessListener { location ->
                            locationRequestPending = false
                            if (location != null) {
                                mapView.setLocation(location.latitude, location.longitude)
                                currentOnLocationPicked.value(location.latitude, location.longitude)
                            } else Toast.makeText(context, "Could not get your location.", Toast.LENGTH_LONG).show()
                        }
                        .addOnFailureListener {
                            locationRequestPending = false
                            Toast.makeText(context, "Could not get your location.", Toast.LENGTH_LONG).show()
                        }
                }
        } catch (e: SecurityException) {
            locationRequestPending = false
            Toast.makeText(context, "Location permission is needed to move the pin.", Toast.LENGTH_LONG).show()
        }
    }
    val locationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
        if (results[Manifest.permission.ACCESS_FINE_LOCATION] == true || results[Manifest.permission.ACCESS_COARSE_LOCATION] == true) requestCurrentLocation()
        else {
            locationRequestPending = false
            Toast.makeText(context, "Allow location access to move the pin to your phone.", Toast.LENGTH_LONG).show()
        }
    }
    LaunchedEffect(lat, lng) { mapView.setLocation(lat, lng) }
    DisposableEffect(mapView) { onDispose { mapView.close() } }
    Box(modifier = modifier) {
        AndroidView(modifier = Modifier.matchParentSize(), factory = { mapView }, update = {})
        androidx.compose.material3.Surface(
            modifier = Modifier.align(Alignment.BottomStart).padding(6.dp),
            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.88f),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp),
        ) {
            androidx.compose.material3.Text(
                text = "© TomTom",
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                color = androidx.compose.ui.graphics.Color.DarkGray,
            )
        }
        Column(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
            FloatingActionButton(onClick = {
                val permitted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (locationRequestPending) return@FloatingActionButton
                locationRequestPending = true
                if (permitted) requestCurrentLocation()
                else locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            }, modifier = Modifier.padding(bottom = 8.dp)) {
                Icon(Icons.Default.MyLocation, contentDescription = "Use current phone location")
            }
            FloatingActionButton(onClick = mapView::zoomIn, modifier = Modifier.padding(bottom = 8.dp)) {
                Icon(Icons.Default.Add, contentDescription = "Zoom in")
            }
            FloatingActionButton(onClick = mapView::zoomOut) {
                Icon(Icons.Default.Remove, contentDescription = "Zoom out")
            }
        }
    }
}

private class TomTomTileMapView(
    context: android.content.Context,
    private val apiKey: String,
    private val onLocationPicked: (Double, Double) -> Unit,
) : View(context) {
    private var zoom = 14
    private val tileSize = 256
    private val executor = Executors.newFixedThreadPool(4)
    private val tiles = ConcurrentHashMap<String, Bitmap>()
    private val requested = ConcurrentHashMap.newKeySet<String>()
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private var centerLat = 12.9716
    private var centerLng = 77.5946
    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var moved = false
    private var scaleAccumulator = 1f
    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            scaleAccumulator *= detector.scaleFactor
            when {
                scaleAccumulator >= 1.25f -> {
                    zoomIn()
                    scaleAccumulator = 1f
                }
                scaleAccumulator <= 0.8f -> {
                    zoomOut()
                    scaleAccumulator = 1f
                }
            }
            return true
        }
    })
    private val worldSize get() = tileSize * (1 shl zoom).toDouble()

    fun setLocation(lat: Double, lng: Double) {
        if (!lat.isFinite() || !lng.isFinite()) return
        if (centerLat == lat && centerLng == lng) return
        centerLat = lat
        centerLng = lng
        invalidate()
    }

    fun zoomIn() { zoom = (zoom + 1).coerceAtMost(19); invalidate() }
    fun zoomOut() { zoom = (zoom - 1).coerceAtLeast(3); invalidate() }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.rgb(238, 242, 245))
        if (width == 0 || height == 0) return
        val center = worldPoint(centerLat, centerLng)
        val left = center.first - width / 2.0
        val top = center.second - height / 2.0
        val minX = floor(left / tileSize).toInt()
        val maxX = floor((left + width) / tileSize).toInt()
        val minY = floor(top / tileSize).toInt()
        val maxY = floor((top + height) / tileSize).toInt()
        val count = 1 shl zoom
        for (x in minX..maxX) for (y in minY..maxY) {
            if (y !in 0 until count) continue
            val wrappedX = ((x % count) + count) % count
            val requestZoom = zoom
            val key = "$requestZoom/$wrappedX/$y"
            val px = (x * tileSize - left).toFloat()
            val py = (y * tileSize - top).toFloat()
            val bitmap = tiles[key]
            if (bitmap != null) {
                canvas.drawBitmap(bitmap, null, android.graphics.RectF(px, py, px + tileSize, py + tileSize), paint)
            } else {
                fetchTile(key, requestZoom, wrappedX, y)
            }
        }
        drawPin(canvas, width / 2f, height / 2f)
    }

    private fun fetchTile(key: String, requestZoom: Int, x: Int, y: Int) {
        if (!requested.add(key)) return
        executor.execute {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("https://api.tomtom.com/map/1/tile/basic/main/$requestZoom/$x/$y.png?key=$apiKey")
                connection = (url.openConnection() as HttpURLConnection).apply { connectTimeout = 12000; readTimeout = 12000 }
                val code = connection.responseCode
                if (code == 200) {
                    val bitmap = connection.inputStream.use { BitmapFactory.decodeStream(it) }
                    if (bitmap != null) tiles[key] = bitmap else Log.e("TomTomMapPicker", "Tile decode failed: $x/$y")
                } else {
                    Log.e("TomTomMapPicker", "TomTom tile HTTP $code for $x/$y")
                }
            } catch (e: Exception) {
                Log.e("TomTomMapPicker", "TomTom tile request failed for $x/$y: ${e.message}")
            } finally {
                connection?.disconnect()
                postInvalidate()
            }
        }
    }

    private fun drawPin(canvas: Canvas, x: Float, y: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0, 102, 132); style = Paint.Style.FILL }
        val path = Path().apply {
            moveTo(x, y + 18); cubicTo(x - 24, y - 5, x - 17, y - 25, x, y - 25)
            cubicTo(x + 17, y - 25, x + 24, y - 5, x, y + 18); close()
        }
        canvas.drawPath(path, p)
        p.color = Color.WHITE
        canvas.drawCircle(x, y - 8, 6f, p)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                // The map sits inside a vertically scrolling form. Keep vertical drags
                // routed to the map instead of letting the form steal them mid-gesture.
                parent?.requestDisallowInterceptTouchEvent(true)
                downX = event.x
                downY = event.y
                lastX = event.x
                lastY = event.y
                moved = false
                return true
            }
            MotionEvent.ACTION_POINTER_DOWN -> { moved = true; return true }
            MotionEvent.ACTION_MOVE -> {
                if (event.pointerCount > 1) {
                    moved = true
                    return true
                }
                val dx = event.x - lastX; val dy = event.y - lastY
                if (kotlin.math.abs(event.x - downX) + kotlin.math.abs(event.y - downY) > 8f) moved = true
                if (moved) {
                    val center = worldPoint(centerLat, centerLng)
                    val coords = geoPoint(center.first - dx, center.second - dy)
                    centerLat = coords.first; centerLng = coords.second
                    invalidate()
                }
                lastX = event.x; lastY = event.y; return true
            }
            MotionEvent.ACTION_POINTER_UP -> {
                if (event.pointerCount > 1) {
                    val remainingIndex = if (event.actionIndex == 0) 1 else 0
                    lastX = event.getX(remainingIndex)
                    lastY = event.getY(remainingIndex)
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (!moved) {
                    val center = worldPoint(centerLat, centerLng)
                    val coords = geoPoint(center.first + event.x - width / 2.0, center.second + event.y - height / 2.0)
                    centerLat = coords.first; centerLng = coords.second
                }
                // The pin is centered on the map. Panning moves its selected coordinates
                // too, including vertical drags; report the final center after every gesture.
                onLocationPicked(centerLat, centerLng)
                invalidate()
                parent?.requestDisallowInterceptTouchEvent(false)
                performClick(); return true
            }
            MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                moved = false
                scaleAccumulator = 1f
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean { super.performClick(); return true }

    private fun worldPoint(lat: Double, lng: Double): Pair<Double, Double> {
        val x = (lng + 180.0) / 360.0 * worldSize
        val sinLat = kotlin.math.sin(lat.coerceIn(-85.0, 85.0) * PI / 180.0)
        val y = (0.5 - kotlin.math.ln((1 + sinLat) / (1 - sinLat)) / (4 * PI)) * worldSize
        return x to y
    }

    private fun geoPoint(x: Double, y: Double): Pair<Double, Double> {
        val lng = x / worldSize * 360.0 - 180.0
        val n = PI - 2.0 * PI * y / worldSize
        val lat = 180.0 / PI * atan(sinh(n))
        return lat.coerceIn(-85.0, 85.0) to lng
    }

    fun close() { executor.shutdownNow(); tiles.values.forEach { it.recycle() }; tiles.clear() }
}
