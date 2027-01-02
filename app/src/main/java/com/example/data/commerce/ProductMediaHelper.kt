package com.example.data.commerce

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

private const val MAX_PHOTO_DIMENSION_PX = 420
private const val JPEG_QUALITY = 58
private const val MAX_VIDEO_BYTES = 40L * 1024L * 1024L

object ProductMediaHelper {

    /**
     * Resolves imageUrl strings stored in Firestore (`https://`, local file paths, or
     * `data:image/jpeg;base64,...`) into a model Coil 2.7 renders natively.
     */
    fun resolveImageModel(src: String): Any? {
        val clean = src.trim()
        if (clean.isEmpty()) return null
        return when {
            clean.startsWith("data:image", ignoreCase = true) -> {
                val commaIdx = clean.indexOf(',')
                if (commaIdx <= 0) null
                else try {
                    Base64.decode(clean.substring(commaIdx + 1), Base64.DEFAULT)
                } catch (_: Exception) {
                    null
                }
            }
            clean.startsWith("http://", ignoreCase = true) ||
                clean.startsWith("https://", ignoreCase = true) ||
                clean.startsWith("content://", ignoreCase = true) -> clean
            clean.startsWith("file://", ignoreCase = true) -> File(Uri.parse(clean).path.orEmpty())
            clean.startsWith("/") -> File(clean)
            else -> clean
        }
    }

    /**
     * Compresses a picked photo (from Android Photo Picker) into a compact Base64 JPEG data URL
     * so up to 5 photos sync safely inside a Firestore product document (<1MB limit).
     */
    suspend fun compressPhotoToDataUrl(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                val origW = boundsOpts.outWidth
                val origH = boundsOpts.outHeight
                if (origW <= 0 || origH <= 0) return@withContext null

                var sampleSize = 1
                while (origW / (sampleSize * 2) >= MAX_PHOTO_DIMENSION_PX ||
                    origH / (sampleSize * 2) >= MAX_PHOTO_DIMENSION_PX
                ) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext null

                val maxSide = maxOf(decoded.width, decoded.height)
                val scaled = if (maxSide > MAX_PHOTO_DIMENSION_PX) {
                    val ratio = MAX_PHOTO_DIMENSION_PX.toFloat() / maxSide.toFloat()
                    val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
                    val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                        if (it !== decoded) decoded.recycle()
                    }
                } else decoded

                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, baos)
                val bytes = baos.toByteArray()
                scaled.recycle()

                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                "data:image/jpeg;base64,$b64"
            } catch (_: Exception) {
                null
            }
        }

    /**
     * Compresses a picked shop/company logo into a crisp, compact Base64 JPEG data URL
     * (max 240px) so logos render fast across every screen and stay well under Firestore limits.
     */
    suspend fun compressLogoToDataUrl(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val maxDim = 240
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                val origW = boundsOpts.outWidth
                val origH = boundsOpts.outHeight
                if (origW <= 0 || origH <= 0) return@withContext null

                var sampleSize = 1
                while (origW / (sampleSize * 2) >= maxDim || origH / (sampleSize * 2) >= maxDim) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext null

                val maxSide = maxOf(decoded.width, decoded.height)
                val scaled = if (maxSide > maxDim) {
                    val ratio = maxDim.toFloat() / maxSide.toFloat()
                    val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
                    val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                        if (it !== decoded) decoded.recycle()
                    }
                } else decoded

                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 72, baos)
                val bytes = baos.toByteArray()
                scaled.recycle()

                "data:image/jpeg;base64,${Base64.encodeToString(bytes, Base64.NO_WRAP)}"
            } catch (_: Exception) {
                null
            }
        }

    /**
     * Copies a picked product video into app-private storage so it stays playable after restart
     * without requesting broad storage permissions.
     */
    suspend fun copyVideoToAppStorage(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(context.filesDir, "product_videos").apply { mkdirs() }
                val outFile = File(dir, "vid_${UUID.randomUUID().toString().take(12)}.mp4")
                var totalBytes = 0L
                context.contentResolver.openInputStream(uri)?.use { input ->
                    outFile.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            totalBytes += read
                            if (totalBytes > MAX_VIDEO_BYTES) {
                                outFile.delete()
                                return@withContext Result.failure(
                                    IllegalArgumentException("Video must be under 40MB. Trim it or paste an HTTPS video URL.")
                                )
                            }
                            output.write(buffer, 0, read)
                        }
                    }
                } ?: return@withContext Result.failure(IllegalStateException("Could not read selected video."))
                Result.success(outFile.absolutePath)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
