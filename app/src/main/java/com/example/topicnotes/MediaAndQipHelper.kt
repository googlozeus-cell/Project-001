package com.example.topicnotes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class QipEmoticon(
    val code: String,
    val emoji: String,
    val title: String
)

object QipSmilesCatalog {
    private const val PREFS_NAME = "qip_smiles_stats"
    private const val KEY_USAGE_JSON = "usage_counts"

    val allItems: List<QipEmoticon> = listOf(
        QipEmoticon(":)", "😊", "Улыбка"),
        QipEmoticon(";)", "😉", "Подмигивание"),
        QipEmoticon(":D", "😄", "Смех"),
        QipEmoticon("*ROFL*", "🤣", "Ржач"),
        QipEmoticon(":(", "😞", "Грусть"),
        QipEmoticon(":'(", "😢", "Плач"),
        QipEmoticon(":-O", "😮", "Удивление"),
        QipEmoticon("8-)", "😎", "Крутой"),
        QipEmoticon(":-*", "😘", "Поцелуй"),
        QipEmoticon("*THUMBS UP*", "👍", "Класс"),
        QipEmoticon("*NO*", "👎", "Не годится"),
        QipEmoticon("*FACEPALM*", "🤦", "Рука-лицо"),
        QipEmoticon("*OK*", "👌", "Окей"),
        QipEmoticon("*STOP*", "🛑", "Стоп"),
        QipEmoticon("*IDEA*", "💡", "Идея"),
        QipEmoticon("*WARNING*", "⚠️", "Внимание"),
        QipEmoticon("*TOOL*", "🔧", "Ремонт"),
        QipEmoticon("*CAR*", "🚗", "Машина"),
        QipEmoticon("*CRAZY*", "🤪", "Псих"),
        QipEmoticon("*IN LOVE*", "😍", "Влюблён"),
        QipEmoticon("*ANGEL*", "😇", "Ангел"),
        QipEmoticon("*DEVIL*", "😈", "Чертенок"),
        QipEmoticon("*DONT_KNOW*", "🤷", "Не знаю"),
        QipEmoticon("*DRINK*", "🍻", "Пиво"),
        QipEmoticon("*COFFEE*", "☕", "Кофе"),
        QipEmoticon("*MUSIC*", "🎵", "Музыка"),
        QipEmoticon("*STAR*", "⭐", "Звезда"),
        QipEmoticon("*HEART*", "❤️", "Сердце"),
        QipEmoticon("*BROKEN*", "💔", "Разбито"),
        QipEmoticon("*FIRE*", "🔥", "Огонь"),
        QipEmoticon("*BOMB*", "💣", "Бомба"),
        QipEmoticon("*SLEEP*", "😴", "Сплю"),
        QipEmoticon("*SICK*", "🤒", "Болею"),
        QipEmoticon("*ANGRY*", "😡", "Злой"),
        QipEmoticon("*SHOCK*", "😱", "Шок"),
        QipEmoticon("*THINK*", "🤔", "Думаю"),
        QipEmoticon("*SHH*", "🤫", "Тихо"),
        QipEmoticon("*CLAP*", "👏", "Браво"),
        QipEmoticon("*PRAY*", "🙏", "Прошу"),
        QipEmoticon("*MUSCLE*", "💪", "Сила"),
        QipEmoticon("*CHECK*", "✅", "Готово"),
        QipEmoticon("*CROSS*", "❌", "Отмена"),
        QipEmoticon("*MONEY*", "💰", "Деньги"),
        QipEmoticon("*TIME*", "⏰", "Время"),
        QipEmoticon("*HOME*", "🏠", "Дом"),
        QipEmoticon("*GARAGE*", "🛠️", "Гараж"),
        QipEmoticon("*FISHING*", "🎣", "Рыбалка"),
        QipEmoticon("*KAYAK*", "🛶", "Байдарка")
    )

    fun recordUsage(context: Context, emoji: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_USAGE_JSON, "{}") ?: "{}"
        val json = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
        val current = json.optInt(emoji, 0)
        json.put(emoji, current + 1)
        prefs.edit().putString(KEY_USAGE_JSON, json.toString()).apply()
    }

    fun getOrderedSmiles(context: Context): List<QipEmoticon> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_USAGE_JSON, "{}") ?: "{}"
        val json = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())

        val usageMap = mutableMapOf<String, Int>()
        val keys = json.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            usageMap[k] = json.optInt(k, 0)
        }

        if (usageMap.isEmpty()) return allItems

        val top10 = allItems
            .filter { (usageMap[it.emoji] ?: 0) > 0 }
            .sortedByDescending { usageMap[it.emoji] ?: 0 }
            .take(10)

        val topEmojis = top10.map { it.emoji }.toSet()
        val rest = allItems.filterNot { it.emoji in topEmojis }

        return top10 + rest
    }
}

object LocalMediaStorage {
    private fun getMediaDir(context: Context): File {
        val dir = File(context.filesDir, "media_store")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun copyAndCompressImage(context: Context, uri: Uri, maxSidePx: Int = 1024): String? {
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return null
            val original = BitmapFactory.decodeStream(input)
            input.close()
            if (original == null) return null

            val ratio = minOf(
                maxSidePx.toFloat() / original.width.coerceAtLeast(1),
                maxSidePx.toFloat() / original.height.coerceAtLeast(1),
                1.0f
            )
            val targetW = (original.width * ratio).toInt().coerceAtLeast(1)
            val targetH = (original.height * ratio).toInt().coerceAtLeast(1)

            val scaled = if (ratio < 1.0f) {
                Bitmap.createScaledBitmap(original, targetW, targetH, true)
            } else {
                original
            }

            val fileName = "img_${UUID.randomUUID()}.jpg"
            val outFile = File(getMediaDir(context), fileName)
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, fos)
            }
            if (scaled != original) original.recycle()
            original.recycle()
            fileName
        } catch (_: Exception) {
            null
        }
    }

    fun loadImageBitmap(context: Context, fileName: String?): ImageBitmap? {
        if (fileName.isNullOrBlank()) return null
        val file = File(getMediaDir(context), fileName)
        if (!file.exists()) return null
        return try {
            BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    fun deleteMediaFile(context: Context, fileName: String?) {
        if (fileName.isNullOrBlank()) return
        try {
            val file = File(getMediaDir(context), fileName)
            if (file.exists()) file.delete()
        } catch (_: Exception) {
        }
    }
}
