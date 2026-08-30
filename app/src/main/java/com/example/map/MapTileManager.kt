package com.example.map

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.util.concurrent.TimeUnit
import kotlin.math.*

/**
 * High-performance asynchronous OpenStreetMap & CARTO Dark Matter tile engine.
 * Downloads, decodes, and caches real-world dark cartographic tiles.
 */
object MapTileManager {

    private const val USER_AGENT = "RadarDZ-CivicPlatform/1.0 (Android; OpenCivicRadar)"
    
    // CARTO Dark Matter provides a dark obsidian basemap
    private val TILE_SERVERS = listOf(
        "https://a.basemaps.cartocdn.com/rastertiles/dark_all",
        "https://b.basemaps.cartocdn.com/rastertiles/dark_all",
        "https://c.basemaps.cartocdn.com/rastertiles/dark_all",
        "https://d.basemaps.cartocdn.com/rastertiles/dark_all"
    )

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    // 64MB memory bitmap cache (approx 500-800 tiles)
    private val cacheSize = (Runtime.getRuntime().maxMemory() / 8).toInt().coerceAtLeast(32 * 1024 * 1024)
    private val memoryCache = object : LruCache<String, Bitmap>(cacheSize) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int = bitmap.byteCount
    }

    private val loadingKeys = mutableSetOf<String>()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // Version counter to trigger Compose canvas invalidation on tile arrival
    private val _tileUpdateSignal = MutableStateFlow(0L)
    val tileUpdateSignal = _tileUpdateSignal.asStateFlow()

    fun getTile(zoom: Int, x: Int, y: Int): Bitmap? {
        val maxTile = 1 shl zoom
        if (x < 0 || x >= maxTile || y < 0 || y >= maxTile) return null

        val key = "$zoom/$x/$y"
        val cached = memoryCache.get(key)
        if (cached != null) {
            return cached
        }

        synchronized(loadingKeys) {
            if (loadingKeys.contains(key)) return null
            loadingKeys.add(key)
        }

        scope.launch {
            try {
                val server = TILE_SERVERS[abs((x + y).hashCode()) % TILE_SERVERS.size]
                val url = "$server/$zoom/$x/$y.png"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val bytes = response.body?.bytes()
                        if (bytes != null && bytes.isNotEmpty()) {
                            val bitmap = BitmapFactory.decodeStream(ByteArrayInputStream(bytes))
                            if (bitmap != null) {
                                memoryCache.put(key, bitmap)
                                _tileUpdateSignal.value = System.currentTimeMillis()
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Silently fallback to vector geometry if tile request fails
            } finally {
                synchronized(loadingKeys) {
                    loadingKeys.remove(key)
                }
            }
        }

        return null
    }

    /**
     * Web Mercator geographic math conversions (EPSG:3857)
     */
    fun latLngToWorld(lat: Double, lng: Double, zoom: Float): Pair<Double, Double> {
        val n = 2.0.pow(zoom.toDouble())
        val worldSize = 256.0 * n

        val x = (lng + 180.0) / 360.0 * worldSize
        val latRad = Math.toRadians(lat.coerceIn(-85.0511, 85.0511))
        val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / Math.PI) / 2.0 * worldSize

        return Pair(x, y)
    }

    fun worldToLatLng(worldX: Double, worldY: Double, zoom: Float): Pair<Double, Double> {
        val n = 2.0.pow(zoom.toDouble())
        val worldSize = 256.0 * n

        val lng = (worldX / worldSize) * 360.0 - 180.0
        val normY = worldY / worldSize
        val latRad = atan(sinh(Math.PI * (1.0 - 2.0 * normY)))
        val lat = Math.toDegrees(latRad)

        return Pair(lat, lng)
    }

    fun getVisibleTiles(
        centerLat: Double,
        centerLng: Double,
        zoom: Float,
        screenWidth: Float,
        screenHeight: Float
    ): List<TileRenderInfo> {
        val intZoom = zoom.toInt().coerceIn(2, 18)
        val zoomFactor = 2.0.pow((zoom - intZoom).toDouble()).toFloat()

        val (centerX, centerY) = latLngToWorld(centerLat, centerLng, zoom)

        val halfW = (screenWidth / 2f).toDouble()
        val halfH = (screenHeight / 2f).toDouble()

        val leftWorld = centerX - halfW
        val rightWorld = centerX + halfW
        val topWorld = centerY - halfH
        val bottomWorld = centerY + halfH

        val tileSizeAtZoom = 256.0 * (2.0.pow((zoom - intZoom).toDouble()))

        val (cAtIntX, cAtIntY) = latLngToWorld(centerLat, centerLng, intZoom.toFloat())
        val leftTile = floor((cAtIntX - (halfW / zoomFactor)) / 256.0).toInt().coerceAtLeast(0)
        val rightTile = ceil((cAtIntX + (halfW / zoomFactor)) / 256.0).toInt()
        val topTile = floor((cAtIntY - (halfH / zoomFactor)) / 256.0).toInt().coerceAtLeast(0)
        val bottomTile = ceil((cAtIntY + (halfH / zoomFactor)) / 256.0).toInt()

        val maxTile = 1 shl intZoom
        val result = mutableListOf<TileRenderInfo>()

        for (x in leftTile..rightTile) {
            val wrapX = ((x % maxTile) + maxTile) % maxTile
            for (y in topTile..bottomTile) {
                if (y in 0 until maxTile) {
                    // Screen position of tile top-left
                    val tileWorldX = x * 256.0 * zoomFactor
                    val tileWorldY = y * 256.0 * zoomFactor

                    val screenX = (tileWorldX - leftWorld).toFloat()
                    val screenY = (tileWorldY - topWorld).toFloat()
                    val tileSizeOnScreen = (256.0 * zoomFactor).toFloat()

                    result.add(
                        TileRenderInfo(
                            zoom = intZoom,
                            x = wrapX,
                            y = y,
                            screenX = screenX,
                            screenY = screenY,
                            size = tileSizeOnScreen
                        )
                    )
                }
            }
        }
        return result
    }
}

data class TileRenderInfo(
    val zoom: Int,
    val x: Int,
    val y: Int,
    val screenX: Float,
    val screenY: Float,
    val size: Float
)
