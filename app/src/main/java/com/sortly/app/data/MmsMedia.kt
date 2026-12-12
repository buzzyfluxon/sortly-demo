package com.sortly.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.ByteArrayOutputStream

/** Prepares attachments so carriers accept them: images are shrunk to roughly 300 KB. */
object MmsMedia {
    const val MAX_IMAGE_BYTES = 300 * 1024
    const val MAX_OTHER_BYTES = 1_000_000

    class Prepared(val bytes: ByteArray, val mime: String)

    fun prepare(ctx: Context, uri: Uri): Result<Prepared> = runCatching {
        val mime = ctx.contentResolver.getType(uri) ?: "application/octet-stream"
        if (mime.startsWith("image/") && mime != "image/gif") {
            Prepared(compressImage(ctx, uri), "image/jpeg")
        } else {
            val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Could not read the attachment")
            if (bytes.size > MAX_OTHER_BYTES) error("Attachment is too large for MMS (limit about 1 MB)")
            Prepared(bytes, mime)
        }
    }

    fun decodeSampled(ctx: Context, uri: Uri, maxPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxPx || bounds.outHeight / (sample * 2) >= maxPx) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }

    private fun rotationOf(ctx: Context, uri: Uri): Float = runCatching {
        ctx.contentResolver.openInputStream(uri)?.use { s ->
            when (ExifInterface(s).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }
    }.getOrNull() ?: 0f

    private fun compressImage(ctx: Context, uri: Uri): ByteArray {
        var bmp = decodeSampled(ctx, uri, 1280) ?: error("Could not read the image")
        val rot = rotationOf(ctx, uri)
        if (rot != 0f) bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(rot) }, true)
        var best = ByteArray(0)
        repeat(4) { round ->
            for (q in intArrayOf(85, 70, 55, 40)) {
                val out = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, q, out)
                best = out.toByteArray()
                if (best.size <= MAX_IMAGE_BYTES) return best
            }
            if (round < 3) bmp = Bitmap.createScaledBitmap(bmp, (bmp.width * 0.75f).toInt().coerceAtLeast(1), (bmp.height * 0.75f).toInt().coerceAtLeast(1), true)
        }
        return best
    }
}
