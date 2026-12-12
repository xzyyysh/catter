package f3l1x.catter.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import f3l1x.catter.util.Http
import f3l1x.catter.util.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Collections

private const val MAX_EDGE_PX = 720
private const val CACHE_BYTES = 12 * 1024 * 1024

private val cache = object : LruCache<String, ImageBitmap>(CACHE_BYTES) {
    override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
}

private val missing: MutableSet<String> = Collections.synchronizedSet(mutableSetOf<String>())

@Composable
fun RemoteThumbnail(url: String, modifier: Modifier = Modifier) {
    var bitmap by remember(url) { mutableStateOf(cache.get(url)) }

    LaunchedEffect(url) {
        if (bitmap != null || url in missing) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) { load(url) }
        if (loaded == null) missing.add(url) else cache.put(url, loaded)
        bitmap = loaded
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        bitmap?.let { image ->
            Image(
                bitmap = image,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

private fun load(url: String): ImageBitmap? {
    val bitmap = candidates(url).firstNotNullOfOrNull { decode(it) }
    if (bitmap == null) Logger.d("thumbnail unavailable: ${url.substringAfterLast('/')}")
    return bitmap
}

private fun candidates(url: String): List<String> =
    if (url.contains("maxresdefault")) {
        listOf(url, url.replace("maxresdefault", "hqdefault"))
    } else {
        listOf(url)
    }

private fun decode(url: String): ImageBitmap? = runCatching {
    val connection = Http.connection(url, mapOf("Accept-Encoding" to "identity"), readTimeoutMs = 10_000)
    try {
        if (connection.responseCode !in 200..299) return@runCatching null
        val bytes = connection.inputStream.use { it.readBytes() }
        if (bytes.isEmpty()) return@runCatching null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight) }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
    } finally {
        connection.disconnect()
    }
}.getOrNull()

private fun sampleSize(width: Int, height: Int): Int {
    var size = 1
    if (width <= 0 || height <= 0) return size
    while (width / (size * 2) >= MAX_EDGE_PX && height / (size * 2) >= MAX_EDGE_PX) size *= 2
    return size
}
