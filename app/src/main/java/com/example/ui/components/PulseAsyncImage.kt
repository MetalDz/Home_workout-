package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lightweight, zero-dependency local drawable loader that decodes bundled WebP/PNG
 * resources off the main thread on Dispatchers.IO using RGB_565 (50% lower bitmap RAM
 * for opaque artwork) and caches decoded bitmaps in a bounded in-memory LruCache.
 * Eliminates the need for Coil + OkHttp3 when only local resources are displayed.
 */
private object LocalBitmapCache {
    // 4 MiB cache easily holds all bundled card/hero WebP images decoded in RGB_565.
    private const val MAX_BYTES = 4 * 1024 * 1024
    private val cache = object : LruCache<Int, ImageBitmap>(MAX_BYTES) {
        override fun sizeOf(key: Int, value: ImageBitmap): Int = value.width * value.height * 2
    }

    fun get(resId: Int): ImageBitmap? = synchronized(cache) { cache.get(resId) }

    fun put(resId: Int, bitmap: ImageBitmap) {
        synchronized(cache) { cache.put(resId, bitmap) }
    }
}

@Composable
fun PulseAsyncImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    crossfade: Boolean = true
) {
    if (LocalInspectionMode.current) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
            alignment = alignment
        )
        return
    }

    val context = LocalContext.current
    val cached = remember(resId) { LocalBitmapCache.get(resId) }
    val loadedBitmap by produceState(initialValue = cached, key1 = context, key2 = resId) {
        if (value == null) {
            val decoded = withContext(Dispatchers.IO) {
                runCatching {
                    val opts = BitmapFactory.Options().apply {
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                    BitmapFactory.decodeResource(context.resources, resId, opts)?.asImageBitmap()
                }.getOrNull()
            }
            if (decoded != null) {
                LocalBitmapCache.put(resId, decoded)
                value = decoded
            }
        }
    }

    val bitmap = loadedBitmap
    if (bitmap != null) {
        var targetAlpha by remember(resId) { mutableFloatStateOf(if (cached != null || !crossfade) 1f else 0f) }
        LaunchedEffect(resId, cached == null) {
            targetAlpha = 1f
        }
        val alpha by animateFloatAsState(
            targetValue = targetAlpha,
            animationSpec = tween(durationMillis = if (crossfade && cached == null) 160 else 0),
            label = "pulse_image_fade"
        )
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            modifier = modifier.graphicsLayer { this.alpha = alpha },
            contentScale = contentScale,
            alignment = alignment
        )
    } else {
        Box(modifier = modifier)
    }
}
