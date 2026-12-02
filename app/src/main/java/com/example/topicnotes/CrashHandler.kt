package com.example.topicnotes

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppErrorCode(val code: String, val title: String) {
    BACKUP_EXPORT("ERR-101", "Ошибка экспорта резервной копии ZIP"),
    BACKUP_IMPORT("ERR-102", "Ошибка импорта резервной копии ZIP"),
    MEDIA_LOAD("ERR-201", "Ошибка загрузки или сжатия изображения"),
    MEDIA_DELETE("ERR-202", "Ошибка удаления медиафайла"),
    STORAGE_IO("ERR-301", "Ошибка чтения или сохранения базы заметок"),
    UI_CRASH("ERR-999", "Критический сбой интерфейса или системы")
}

data class RecordedErrorReport(
    val code: String,
    val title: String,
    val details: String,
    val timestamp: String
)

object CrashHandler {
    private const val PREFS_NAME = "topic_notes_crash_logs"
    private const val KEY_PENDING_CRASH = "pending_crash_report"
    private const val KEY_LAST_ERROR = "last_non_fatal_error"

    fun install(context: Context) {
        val appContext = context.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val reportText = formatReport(
                    appContext,
                    AppErrorCode.UI_CRASH,
                    "Поток: ${thread.name}",
                    throwable
                )
                appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_PENDING_CRASH, reportText)
                    .putString(KEY_LAST_ERROR, reportText)
                    .commit()
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    fun recordNonFatal(
        context: Context,
        errorCode: AppErrorCode,
        userContext: String,
        throwable: Throwable? = null
    ): RecordedErrorReport {
        val reportText = formatReport(context, errorCode, userContext, throwable)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_ERROR, reportText)
            .apply()
        val stamp = SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault()).format(Date())
        return RecordedErrorReport(
            code = errorCode.code,
            title = errorCode.title,
            details = reportText,
            timestamp = stamp
        )
    }

    fun consumePendingCrash(context: Context): RecordedErrorReport? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_PENDING_CRASH, null) ?: return null
        prefs.edit().remove(KEY_PENDING_CRASH).apply()
        val stamp = SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault()).format(Date())
        return RecordedErrorReport(
            code = AppErrorCode.UI_CRASH.code,
            title = AppErrorCode.UI_CRASH.title,
            details = raw,
            timestamp = stamp
        )
    }

    fun getLastErrorReport(context: Context): String? {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_ERROR, null)
    }

    fun defaultLogFileName(): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.getDefault()).format(Date())
        return "topicnotes_error_$stamp.txt"
    }

    fun saveReportToUri(context: Context, uri: Uri, reportText: String): Boolean {
        return runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(reportText.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Не удалось открыть поток для сохранения лога")
            true
        }.getOrDefault(false)
    }

    fun shareReportWithDeveloper(context: Context, report: RecordedErrorReport) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Отчёт об ошибке [${report.code}] — Мои заметки")
            putExtra(Intent.EXTRA_TEXT, report.details)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(sendIntent, "Отправить отчёт об ошибке").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    private fun formatReport(
        context: Context,
        errorCode: AppErrorCode,
        userContext: String,
        throwable: Throwable?
    ): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        val pkgInfo = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0)
        }.getOrNull()
        val versionName = pkgInfo?.versionName ?: "unknown"

        val sw = StringWriter()
        if (throwable != null) {
            throwable.printStackTrace(PrintWriter(sw))
        }

        return buildString {
            appendLine("=== ОТЧЁТ ОБ ОШИБКЕ «МОИ ЗАМЕТКИ» ===")
            appendLine("Код ошибки: ${errorCode.code}")
            appendLine("Описание: ${errorCode.title}")
            appendLine("Дата и время: $stamp")
            appendLine("Версия приложения: $versionName")
            appendLine("Устройство: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, SDK ${Build.VERSION.SDK_INT})")
            if (userContext.isNotBlank()) {
                appendLine("Контекст операции: $userContext")
            }
            if (throwable != null) {
                appendLine()
                appendLine("--- Стек вызовов ---")
                appendLine(sw.toString().take(4500))
            }
        }
    }
}

@Composable
fun ErrorReportDialog(
    report: RecordedErrorReport,
    onDismiss: () -> Unit,
    onSaveLog: () -> Unit,
    onSendToDeveloper: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Сбой [${report.code}]",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(report.title, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "Вы можете сохранить файл диагностики или сразу отправить отчёт разработчику.",
                    style = MaterialTheme.typography.bodySmall
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = report.details,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onSendToDeveloper) {
                Text("Отправить отчёт")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onSaveLog) {
                    Text("Сохранить")
                }
                TextButton(onClick = onDismiss) {
                    Text("Закрыть")
                }
            }
        }
    )
}
