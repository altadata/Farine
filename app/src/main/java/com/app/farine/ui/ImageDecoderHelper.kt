package com.app.farine.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

object ImageDecoderHelper {

    fun calculateInSampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return max(1, inSampleSize)
    }

    suspend fun decodeFileSampled(
        path: String,
        reqWidth: Int = 1280,
        reqHeight: Int = 1280
    ): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.exists() || !file.isFile) return@withContext null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqWidth, reqHeight)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeFile(path, options)
    }

    suspend fun decodeUriSampled(
        context: Context,
        uri: Uri,
        reqWidth: Int = 1280,
        reqHeight: Int = 1280
    ): Bitmap? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqWidth, reqHeight)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
    }
}

@Composable
fun rememberSampledFileBitmap(
    photoPath: String?,
    reqWidth: Int = 1280,
    reqHeight: Int = 1280
): State<Bitmap?> = produceState<Bitmap?>(initialValue = null, key1 = photoPath, key2 = reqWidth, key3 = reqHeight) {
    value = if (photoPath.isNullOrBlank()) {
        null
    } else {
        ImageDecoderHelper.decodeFileSampled(photoPath, reqWidth, reqHeight)
    }
}

@Composable
fun rememberSampledUriBitmap(
    context: Context,
    uri: Uri?,
    reqWidth: Int = 1280,
    reqHeight: Int = 1280
): State<Bitmap?> = produceState<Bitmap?>(initialValue = null, key1 = uri, key2 = reqWidth, key3 = reqHeight) {
    value = if (uri == null) {
        null
    } else {
        ImageDecoderHelper.decodeUriSampled(context, uri, reqWidth, reqHeight)
    }
}