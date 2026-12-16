package io.github.saddexrnx.radardz.data

import android.content.Context
import android.graphics.BitmapFactory
import android.os.SystemClock
import android.util.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.saddexrnx.radardz.BuildConfig
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Map pictures. With a CARTO key it uses their dark map; without one it uses OpenStreetMap, which the
 * map then draws in dark colours. Both must be credited on the map. Call from the main thread.
 */
class TileStore(context: Context) {
    private val key = BuildConfig.CARTO_KEY
    val isCarto: Boolean = key.isNotEmpty()
    val maxZoom: Int = if (isCarto) 18 else 19

    /** Goes up when a tile arrives, so the map knows it has to draw again. */
    var version by mutableIntStateOf(0)
        private set

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .cache(Cache(File(context.cacheDir, "tiles"), 80L * 1024 * 1024))
        .build()
    private val memory = object : LruCache<String, ImageBitmap>((Runtime.getRuntime().maxMemory() / 8).toInt()) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }
    private val loading = HashSet<String>()
    private val retryAt = HashMap<String, Long>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val io = Dispatchers.IO.limitedParallelism(4)

    fun peek(z: Int, x: Int, y: Int): ImageBitmap? = memory.get("$z/$x/$y")

    fun get(z: Int, x: Int, y: Int): ImageBitmap? {
        val id = "$z/$x/$y"
        memory.get(id)?.let { return it }
        if (id in loading || (retryAt[id] ?: 0) > SystemClock.elapsedRealtime()) return null
        loading += id
        scope.launch {
            val tile = withContext(io) { runCatching { download(id) }.getOrNull() }
            loading -= id
            if (tile == null) {
                retryAt[id] = SystemClock.elapsedRealtime() + 20_000
            } else {
                retryAt -= id
                memory.put(id, tile)
                version++
            }
        }
        return null
    }

    private fun download(id: String): ImageBitmap? {
        val url = if (isCarto) {
            "https://basemaps.cartocdn.com/rastertiles/dark_all/$id.png?key=$key"
        } else {
            "https://tile.openstreetmap.org/$id.png"
        }
        val request = Request.Builder().url(url).header("User-Agent", FireFeed.USER_AGENT).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            return BitmapFactory.decodeStream(response.body?.byteStream())?.asImageBitmap()
        }
    }
}
