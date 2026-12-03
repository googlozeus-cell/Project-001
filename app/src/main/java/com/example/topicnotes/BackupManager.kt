package com.example.topicnotes

import android.content.Context
import android.net.Uri
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object BackupManager {
    private const val MEDIA_DIR_NAME = "media_store"
    private const val JSON_ENTRY_NAME = "notes_topics_v1.json"
    private const val MEDIA_PREFIX = "media/"

    fun defaultBackupFileName(): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.getDefault()).format(Date())
        return "moi_zametki_backup_$stamp.zip"
    }

    suspend fun exportBackupToUri(
        context: Context,
        storageFile: File,
        targetUri: Uri
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val outStream = try {
                context.contentResolver.openOutputStream(targetUri, "wt")
                    ?: context.contentResolver.openOutputStream(targetUri)
            } catch (_: Throwable) {
                context.contentResolver.openOutputStream(targetUri)
            } ?: error("Системный провайдер не предоставил доступ на запись в файл")

            var exportedPhotos = 0
            ZipOutputStream(BufferedOutputStream(outStream)).use { zipOut ->
                if (storageFile.exists() && storageFile.isFile) {
                    zipEntryFromFile(zipOut, storageFile, JSON_ENTRY_NAME)
                } else {
                    zipOut.putNextEntry(ZipEntry(JSON_ENTRY_NAME))
                    zipOut.write("[]".toByteArray(Charsets.UTF_8))
                    zipOut.closeEntry()
                }

                val mediaDir = File(context.filesDir, MEDIA_DIR_NAME)
                if (mediaDir.exists() && mediaDir.isDirectory) {
                    val addedNames = mutableSetOf<String>()
                    mediaDir.listFiles()?.forEach { file ->
                        if (file.isFile && file.length() > 0 && addedNames.add(file.name)) {
                            zipEntryFromFile(zipOut, file, "$MEDIA_PREFIX${file.name}")
                            exportedPhotos++
                        }
                    }
                }
                zipOut.finish()
            }
            Result.success("Резервная копия сохранена (фото: $exportedPhotos)")
        } catch (t: Throwable) {
            CrashHandler.recordNonFatal(
                context,
                AppErrorCode.BACKUP_EXPORT,
                "Экспорт ZIP в URI: $targetUri",
                t
            )
            Result.failure(t)
        }
    }

    suspend fun importBackupFromUri(
        context: Context,
        storageFile: File,
        sourceUri: Uri
    ): Result<String> = withContext(Dispatchers.IO) {
        val tempDir = File(context.cacheDir, "backup_restore_tmp")
        try {
            val inStream = context.contentResolver.openInputStream(sourceUri)
                ?: error("Не удалось открыть выбранный архив для чтения")

            tempDir.deleteRecursively()
            tempDir.mkdirs()

            var hasJson = false
            ZipInputStream(BufferedInputStream(inStream)).use { zipIn ->
                var entry: ZipEntry? = zipIn.nextEntry
                while (entry != null) {
                    val safeName = File(entry.name).name
                    if (!entry.isDirectory && safeName.isNotBlank()) {
                        if (entry.name == JSON_ENTRY_NAME || safeName == JSON_ENTRY_NAME) {
                            val outJson = File(tempDir, JSON_ENTRY_NAME)
                            writeStreamToFile(zipIn, outJson)
                            hasJson = true
                        } else if (entry.name.startsWith(MEDIA_PREFIX) || entry.name.contains("/")) {
                            val outMedia = File(tempDir, "media/$safeName").apply {
                                parentFile?.mkdirs()
                            }
                            writeStreamToFile(zipIn, outMedia)
                        }
                    }
                    zipIn.closeEntry()
                    entry = zipIn.nextEntry
                }
            }

            if (!hasJson) {
                error("В выбранном архиве отсутствует файл данных $JSON_ENTRY_NAME")
            }

            val restoredJson = File(tempDir, JSON_ENTRY_NAME)
            storageFile.parentFile?.mkdirs()
            restoredJson.copyTo(storageFile, overwrite = true)

            val mediaDir = File(context.filesDir, MEDIA_DIR_NAME).apply {
                deleteRecursively()
                mkdirs()
            }
            val extractedMediaDir = File(tempDir, "media")
            var restoredPhotos = 0
            if (extractedMediaDir.exists() && extractedMediaDir.isDirectory) {
                extractedMediaDir.listFiles()?.forEach { imgFile ->
                    if (imgFile.isFile) {
                        imgFile.copyTo(File(mediaDir, imgFile.name), overwrite = true)
                        restoredPhotos++
                    }
                }
            }

            Result.success("Данные и фото ($restoredPhotos шт.) успешно восстановлены")
        } catch (t: Throwable) {
            CrashHandler.recordNonFatal(
                context,
                AppErrorCode.BACKUP_IMPORT,
                "Импорт ZIP из URI: $sourceUri",
                t
            )
            Result.failure(t)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private fun zipEntryFromFile(zipOut: ZipOutputStream, file: File, entryName: String) {
        zipOut.putNextEntry(ZipEntry(entryName))
        FileInputStream(file).use { input ->
            input.copyTo(zipOut)
        }
        zipOut.closeEntry()
    }

    private fun writeStreamToFile(input: java.io.InputStream, target: File) {
        FileOutputStream(target).use { output ->
            val buf = ByteArray(8192)
            var len = input.read(buf)
            while (len > 0) {
                output.write(buf, 0, len)
                len = input.read(buf)
            }
            output.flush()
        }
    }

    fun showToast(context: Context, message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
}
