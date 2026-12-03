package com.example.topicnotes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object LocalMediaStorage {
    private const val MEDIA_DIR_NAME = "media_store"

    fun copyAndCompressImage(
        context: Context,
        sourceUri: Uri,
        maxSidePx: Int = 1280,
        onError: ((RecordedErrorReport) -> Unit)? = null
    ): String? {
        return try {
            // 1. Считываем только размеры изображения без выделения памяти под пиксели
            val boundsOpts = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, boundsOpts)
            }

            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                val rep = CrashHandler.recordNonFatal(
                    context,
                    AppErrorCode.MEDIA_LOAD,
                    "Не удалось определить размеры изображения по URI: $sourceUri"
                )
                onError?.invoke(rep)
                return null
            }

            // 2. Вычисляем коэффициент уменьшения inSampleSize
            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > maxSidePx * 2 ||
                boundsOpts.outHeight / sampleSize > maxSidePx * 2
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            val rawBitmap = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            }

            if (rawBitmap == null) {
                val rep = CrashHandler.recordNonFatal(
                    context,
                    AppErrorCode.MEDIA_LOAD,
                    "BitmapFactory вернул null для URI: $sourceUri"
                )
                onError?.invoke(rep)
                return null
            }

            // 3. Корректируем поворот по EXIF (если поддерживается)
            val rotatedBitmap = applyExifRotation(context, sourceUri, rawBitmap)

            // 4. Точное масштабирование до maxSidePx
            val finalBitmap = scaleDownIfNeeded(rotatedBitmap, maxSidePx)
            if (finalBitmap !== rotatedBitmap) {
                rotatedBitmap.recycle()
            }

            val mediaDir = File(context.filesDir, MEDIA_DIR_NAME).apply { mkdirs() }
            val fileName = "img_${UUID.randomUUID()}.jpg"
            val outFile = File(mediaDir, fileName)

            FileOutputStream(outFile).use { fos ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 85, fos)
                fos.flush()
            }
            finalBitmap.recycle()
            fileName
        } catch (t: Throwable) {
            val rep = CrashHandler.recordNonFatal(
                context,
                AppErrorCode.MEDIA_LOAD,
                "Исключение при обработке изображения URI: $sourceUri",
                t
            )
            onError?.invoke(rep)
            null
        }
    }

    fun loadImageBitmap(context: Context, fileName: String?): ImageBitmap? {
        if (fileName.isNullOrBlank()) return null
        return try {
            val file = File(File(context.filesDir, MEDIA_DIR_NAME), fileName)
            if (!file.exists() || !file.isFile) return null
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }

    fun deleteMediaFile(context: Context, fileName: String?) {
        if (fileName.isNullOrBlank()) return
        runCatching {
            val file = File(File(context.filesDir, MEDIA_DIR_NAME), fileName)
            if (file.exists()) file.delete()
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxSidePx: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val maxSide = maxOf(w, h)
        if (maxSide <= maxSidePx) return bitmap
        val ratio = maxSidePx.toFloat() / maxSide.toFloat()
        val targetW = (w * ratio).toInt().coerceAtLeast(1)
        val targetH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun applyExifRotation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        return try {
            val orientation = context.contentResolver.openInputStream(uri)?.use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val degrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (degrees == 0f) return bitmap

            val matrix = Matrix().apply { postRotate(degrees) }
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated !== bitmap) bitmap.recycle()
            rotated
        } catch (_: Throwable) {
            bitmap
        }
    }
}
