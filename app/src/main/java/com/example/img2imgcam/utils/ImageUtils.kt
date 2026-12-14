package com.example.img2imgcam.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.camera.core.ImageProxy
import androidx.core.graphics.drawable.toBitmap
import coil.Coil
import coil.request.ImageRequest
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import kotlin.coroutines.resume

fun Bitmap.toBase64(): String {
    val bos = ByteArrayOutputStream()
    compress(Bitmap.CompressFormat.JPEG, 90, bos)
    return Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP)
}

fun String.base64ToBitmap(): Bitmap? {
    return try {
        // Dukung juga format "data:image/jpeg;base64,...."
        val clean = substringAfter("base64,", this)
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (e: Exception) {
        null
    }
}

fun Bitmap.toImagePart(): RequestBody {
    val bos = ByteArrayOutputStream()
    compress(Bitmap.CompressFormat.JPEG, 90, bos)
    val media = "image/jpeg".toMediaTypeOrNull()
    return bos.toByteArray().toRequestBody(media)
}

fun String.toTextPart(): RequestBody {
    return toRequestBody("text/plain".toMediaTypeOrNull())
}

/**
 * Fallback bila [ImageProxy.toBitmap] gagal/throw:
 * decode byte JPEG langsung dari plane pertama.
 */
fun ImageProxy.decodeJpegToBitmap(): Bitmap? {
    return try {
        val buffer = planes[0].buffer
        buffer.rewind()
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (e: Exception) {
        null
    }
}

/**
 * Muat bitmap dari URL — dipakai bila field `output` API berupa URL gambar
 * (bukan base64).
 */
suspend fun String.loadBitmapFromUrl(context: Context): Bitmap? {
    return suspendCancellableCoroutine { cont ->
        val request = ImageRequest.Builder(context)
            .data(this)
            .allowHardware(false)
            .target(
                onSuccess = { drawable -> cont.resume(drawable.toBitmap()) },
                onError = { cont.resume(null) }
            )
            .build()
        Coil.imageLoader(context).enqueue(request)
    }
}
