package com.worldtech.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.worldtech.ui.theme.LocalWorldtechColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object SampledBitmapCache {
    private val cache = LruCache<String, ImageBitmap>(12)

    fun get(key: String): ImageBitmap? = cache.get(key)

    fun put(key: String, bitmap: ImageBitmap) {
        cache.put(key, bitmap)
    }

    fun decodeSampled(context: Context, @DrawableRes resId: Int, maxDimension: Int): ImageBitmap? {
        val key = "$resId:$maxDimension"
        cache.get(key)?.let { return it }

        val res = context.applicationContext.resources
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(res, resId, boundsOpts)
        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        var sampleSize = 1
        if (origW > 0 && origH > 0) {
            while (origW / (sampleSize * 2) >= maxDimension && origH / (sampleSize * 2) >= maxDimension) {
                sampleSize *= 2
            }
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeResource(res, resId, decodeOpts) ?: return null
        val imageBitmap = decoded.asImageBitmap()
        cache.put(key, imageBitmap)
        return imageBitmap
    }
}

@Composable
fun SampledDrawableImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    maxDimension: Int,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholderColor: Color = LocalWorldtechColors.current.accentTintBg
) {
    val context = LocalContext.current
    val cacheKey = "$resId:$maxDimension"
    val bitmap by produceState<ImageBitmap?>(
        initialValue = SampledBitmapCache.get(cacheKey),
        key1 = context,
        key2 = resId,
        key3 = maxDimension
    ) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    SampledBitmapCache.decodeSampled(context, resId, maxDimension)
                }.getOrNull()
            }
        }
    }

    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(placeholderColor))
    }
}
