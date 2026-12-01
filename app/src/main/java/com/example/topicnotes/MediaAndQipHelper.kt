package com.example.topicnotes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

enum class KolobokMood {
    SMILE, WINK, LAUGH, ROFL, TONGUE, KISS, COOL, ANGEL, DEVIL,
    WALL, FACEPALM, SCRATCH, SHOCK, SAD, CRY, ANGRY,
    THUMBS_UP, THUMBS_DOWN, DANCE, YAHOO, DRINK, COFFEE,
    MUSIC, SLEEP, SICK, SECRET, SORRY, LOVE, IDEA, STAR,
    STOP, WARNING, TOOL, CAR, HOME, GARAGE, MONEY, OK,
    CLAP, PRAY, MUSCLE, BOMB, FIRE, HEART, BROKEN, DONT_KNOW, FISHING, KAYAK
}

data class QipEmoticon(
    val code: String,
    val mood: KolobokMood,
    val title: String
)

object QipSmilesCatalog {
    private const val PREFS_NAME = "qip_smiles_stats"
    private const val KEY_USAGE_JSON = "usage_counts"

    val allItems: List<QipEmoticon> = listOf(
        QipEmoticon("*WALL*", KolobokMood.WALL, "Об стену"),
        QipEmoticon(":)", KolobokMood.SMILE, "Улыбка"),
        QipEmoticon(";)", KolobokMood.WINK, "Подмигивание"),
        QipEmoticon(":D", KolobokMood.LAUGH, "Смех"),
        QipEmoticon("*ROFL*", KolobokMood.ROFL, "Ржач"),
        QipEmoticon(":P", KolobokMood.TONGUE, "Язык"),
        QipEmoticon(":-*", KolobokMood.KISS, "Поцелуй"),
        QipEmoticon("8-)", KolobokMood.COOL, "Крутой"),
        QipEmoticon("O:-)", KolobokMood.ANGEL, "Ангел"),
        QipEmoticon("]:->", KolobokMood.DEVIL, "Чертёнок"),
        QipEmoticon("*FACEPALM*", KolobokMood.FACEPALM, "Рука-лицо"),
        QipEmoticon("*SCRATCH*", KolobokMood.SCRATCH, "Чешу репу"),
        QipEmoticon("=-O", KolobokMood.SHOCK, "Шок"),
        QipEmoticon(":(", KolobokMood.SAD, "Грусть"),
        QipEmoticon(":'(", KolobokMood.CRY, "Плач"),
        QipEmoticon(">:-(", KolobokMood.ANGRY, "Злой"),
        QipEmoticon("*THUMBS UP*", KolobokMood.THUMBS_UP, "Класс"),
        QipEmoticon("*NO*", KolobokMood.THUMBS_DOWN, "Не годится"),
        QipEmoticon("*DANCE*", KolobokMood.DANCE, "Танцы"),
        QipEmoticon("*YAHOO*", KolobokMood.YAHOO, "Ура!"),
        QipEmoticon("*DRINK*", KolobokMood.DRINK, "Пиво"),
        QipEmoticon("*COFFEE*", KolobokMood.COFFEE, "Кофе"),
        QipEmoticon("*MUSIC*", KolobokMood.MUSIC, "Музыка"),
        QipEmoticon("*SLEEP*", KolobokMood.SLEEP, "Сплю"),
        QipEmoticon("*SICK*", KolobokMood.SICK, "Болею"),
        QipEmoticon("*SECRET*", KolobokMood.SECRET, "Секрет"),
        QipEmoticon("*SORRY*", KolobokMood.SORRY, "Извини"),
        QipEmoticon("*IN LOVE*", KolobokMood.LOVE, "Влюблён"),
        QipEmoticon("*IDEA*", KolobokMood.IDEA, "Идея"),
        QipEmoticon("*STAR*", KolobokMood.STAR, "Звезда"),
        QipEmoticon("*OK*", KolobokMood.OK, "Окей"),
        QipEmoticon("*CLAP*", KolobokMood.CLAP, "Браво"),
        QipEmoticon("*PRAY*", KolobokMood.PRAY, "Прошу"),
        QipEmoticon("*MUSCLE*", KolobokMood.MUSCLE, "Сила"),
        QipEmoticon("*DONT_KNOW*", KolobokMood.DONT_KNOW, "Не знаю"),
        QipEmoticon("*STOP*", KolobokMood.STOP, "Стоп"),
        QipEmoticon("*WARNING*", KolobokMood.WARNING, "Внимание"),
        QipEmoticon("*BOMB*", KolobokMood.BOMB, "Бомба"),
        QipEmoticon("*FIRE*", KolobokMood.FIRE, "Огонь"),
        QipEmoticon("*HEART*", KolobokMood.HEART, "Сердце"),
        QipEmoticon("*BROKEN*", KolobokMood.BROKEN, "Разбито"),
        QipEmoticon("*MONEY*", KolobokMood.MONEY, "Деньги"),
        QipEmoticon("*TOOL*", KolobokMood.TOOL, "Ремонт"),
        QipEmoticon("*CAR*", KolobokMood.CAR, "Машина"),
        QipEmoticon("*HOME*", KolobokMood.HOME, "Дом"),
        QipEmoticon("*GARAGE*", KolobokMood.GARAGE, "Гараж"),
        QipEmoticon("*FISHING*", KolobokMood.FISHING, "Рыбалка"),
        QipEmoticon("*KAYAK*", KolobokMood.KAYAK, "Байдарка")
    )

    private val byCodeMap: Map<String, QipEmoticon> = allItems.associateBy { it.code }

    fun findByCode(code: String): QipEmoticon? = byCodeMap[code]

    fun recordUsage(context: Context, code: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_USAGE_JSON, "{}") ?: "{}"
        val json = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
        val current = json.optInt(code, 0)
        json.put(code, current + 1)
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
            .filter { (usageMap[it.code] ?: 0) > 0 }
            .sortedByDescending { usageMap[it.code] ?: 0 }
            .take(10)

        val topCodes = top10.map { it.code }.toSet()
        val rest = allItems.filterNot { it.code in topCodes }
        return top10 + rest
    }
}

@Composable
fun QipKolobokIcon(
    mood: KolobokMood,
    size: Dp = 28.dp,
    animated: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "kolobok_anim")
    val wallShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (animated && mood == KolobokMood.WALL) 1f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wall_hit"
    )
    val bounceShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (animated && (mood == KolobokMood.DANCE || mood == KolobokMood.YAHOO || mood == KolobokMood.ROFL)) 1f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bounce"
    )

    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = minOf(w, h) * 0.42f

        val baseColorTop = when (mood) {
            KolobokMood.ANGRY, KolobokMood.DEVIL -> Color(0xFFFF7043)
            KolobokMood.SICK -> Color(0xFFAED581)
            KolobokMood.SHOCK -> Color(0xFFFFEE58)
            else -> Color(0xFFFFEB3B)
        }
        val baseColorBottom = when (mood) {
            KolobokMood.ANGRY, KolobokMood.DEVIL -> Color(0xFFD84315)
            KolobokMood.SICK -> Color(0xFF7CB342)
            else -> Color(0xFFFBC02D)
        }

        // Специальная отрисовка: Колобок бьётся головой о кирпичную стену (*WALL*)
        if (mood == KolobokMood.WALL) {
            // Кирпичная стена справа
            val wallX = w * 0.68f
            val wallW = w * 0.28f
            drawRect(
                color = Color(0xFFC62828),
                topLeft = Offset(wallX, h * 0.10f),
                size = Size(wallW, h * 0.80f)
            )
            // Швы кирпичей
            val mortar = Color(0xFFEF9A9A)
            for (row in 1..4) {
                val yLine = h * (0.10f + row * 0.16f)
                drawLine(mortar, Offset(wallX, yLine), Offset(wallX + wallW, yLine), strokeWidth = 1.5f)
            }
            drawLine(mortar, Offset(wallX + wallW * 0.5f, h * 0.10f), Offset(wallX + wallW * 0.5f, h * 0.26f), 1.5f)
            drawLine(mortar, Offset(wallX + wallW * 0.5f, h * 0.42f), Offset(wallX + wallW * 0.5f, h * 0.58f), 1.5f)

            // Сам колобок слева, ударяется о стену
            val kRadius = r * 0.78f
            val kCenter = Offset(w * (0.36f + wallShift * 0.15f), cy + h * 0.04f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF176), Color(0xFFFBC02D)),
                    center = Offset(kCenter.x - kRadius * 0.3f, kCenter.y - kRadius * 0.3f),
                    radius = kRadius * 1.4f
                ),
                radius = kRadius,
                center = kCenter
            )
            drawCircle(Color(0xFF6D4C41), radius = kRadius, center = kCenter, style = Stroke(width = 1.6f))
            // Зажмуренный глаз
            drawLine(
                Color(0xFF3E2723),
                Offset(kCenter.x + kRadius * 0.15f, kCenter.y - kRadius * 0.22f),
                Offset(kCenter.x + kRadius * 0.42f, kCenter.y - kRadius * 0.08f),
                strokeWidth = 2f,
                cap = StrokeCap.Round
            )
            drawLine(
                Color(0xFF3E2723),
                Offset(kCenter.x + kRadius * 0.42f, kCenter.y - kRadius * 0.22f),
                Offset(kCenter.x + kRadius * 0.15f, kCenter.y - kRadius * 0.08f),
                strokeWidth = 2f,
                cap = StrokeCap.Round
            )
            // Искры удара при касании стены
            if (wallShift > 0.55f) {
                val sparkColor = Color(0xFFFF6F00)
                drawLine(sparkColor, Offset(wallX - 2f, kCenter.y - kRadius * 0.6f), Offset(wallX - 10f, kCenter.y - kRadius * 1.0f), 2f)
                drawLine(sparkColor, Offset(wallX - 2f, kCenter.y + kRadius * 0.5f), Offset(wallX - 10f, kCenter.y + kRadius * 0.9f), 2f)
            }
            return@Canvas
        }

        val yOffset = -bounceShift * h * 0.07f
        val center = Offset(cx, cy + yOffset)

        // Нимб для ангела
        if (mood == KolobokMood.ANGEL) {
            drawOval(
                color = Color(0xFF4FC3F7),
                topLeft = Offset(cx - r * 0.55f, center.y - r * 1.25f),
                size = Size(r * 1.1f, r * 0.26f),
                style = Stroke(width = 2.2f)
            )
        }

        // Рожки для чертёнка
        if (mood == KolobokMood.DEVIL) {
            val leftHorn = Path().apply {
                moveTo(cx - r * 0.55f, center.y - r * 0.72f)
                lineTo(cx - r * 0.75f, center.y - r * 1.15f)
                lineTo(cx - r * 0.28f, center.y - r * 0.85f)
                close()
            }
            val rightHorn = Path().apply {
                moveTo(cx + r * 0.55f, center.y - r * 0.72f)
                lineTo(cx + r * 0.75f, center.y - r * 1.15f)
                lineTo(cx + r * 0.28f, center.y - r * 0.85f)
                close()
            }
            drawPath(leftHorn, Color(0xFFB71C1C))
            drawPath(rightHorn, Color(0xFFB71C1C))
        }

        // Основной шар колобка с объёмным бликом QIP
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFF9C4), baseColorTop, baseColorBottom),
                center = Offset(center.x - r * 0.32f, center.y - r * 0.32f),
                radius = r * 1.45f
            ),
            radius = r,
            center = center
        )
        drawCircle(
            color = Color(0xFF795548),
            radius = r,
            center = center,
            style = Stroke(width = 1.6f)
        )

        val ink = Color(0xFF2B1B17)
        val eyeY = center.y - r * 0.22f
        val leftEyeX = center.x - r * 0.33f
        val rightEyeX = center.x + r * 0.33f

        // Глаза / очки
        when (mood) {
            KolobokMood.COOL -> {
                drawRoundRect(
                    color = Color(0xFF1A237E),
                    topLeft = Offset(center.x - r * 0.72f, eyeY - r * 0.18f),
                    size = Size(r * 0.64f, r * 0.36f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = Color(0xFF1A237E),
                    topLeft = Offset(center.x + r * 0.08f, eyeY - r * 0.18f),
                    size = Size(r * 0.64f, r * 0.36f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawLine(ink, Offset(center.x - r * 0.1f, eyeY - r * 0.05f), Offset(center.x + r * 0.1f, eyeY - r * 0.05f), 2.5f)
            }
            KolobokMood.WINK -> {
                drawCircle(ink, radius = r * 0.11f, center = Offset(leftEyeX, eyeY))
                drawLine(ink, Offset(rightEyeX - r * 0.14f, eyeY), Offset(rightEyeX + r * 0.14f, eyeY), 2.4f, StrokeCap.Round)
            }
            KolobokMood.LAUGH, KolobokMood.ROFL, KolobokMood.YAHOO -> {
                drawArc(ink, 180f, 180f, false, Offset(leftEyeX - r * 0.14f, eyeY - r * 0.1f), Size(r * 0.28f, r * 0.22f), style = Stroke(2.2f))
                drawArc(ink, 180f, 180f, false, Offset(rightEyeX - r * 0.14f, eyeY - r * 0.1f), Size(r * 0.28f, r * 0.22f), style = Stroke(2.2f))
            }
            KolobokMood.SLEEP -> {
                drawArc(ink, 0f, 180f, false, Offset(leftEyeX - r * 0.14f, eyeY - r * 0.06f), Size(r * 0.28f, r * 0.18f), style = Stroke(2f))
                drawArc(ink, 0f, 180f, false, Offset(rightEyeX - r * 0.14f, eyeY - r * 0.06f), Size(r * 0.28f, r * 0.18f), style = Stroke(2f))
            }
            KolobokMood.LOVE -> {
                drawCircle(Color(0xFFE53935), radius = r * 0.15f, center = Offset(leftEyeX, eyeY))
                drawCircle(Color(0xFFE53935), radius = r * 0.15f, center = Offset(rightEyeX, eyeY))
            }
            else -> {
                drawCircle(Color.White, radius = r * 0.17f, center = Offset(leftEyeX, eyeY))
                drawCircle(Color.White, radius = r * 0.17f, center = Offset(rightEyeX, eyeY))
                drawCircle(ink, radius = r * 0.09f, center = Offset(leftEyeX, eyeY))
                drawCircle(ink, radius = r * 0.09f, center = Offset(rightEyeX, eyeY))
            }
        }

        // Слеза для CRY
        if (mood == KolobokMood.CRY) {
            drawCircle(Color(0xFF29B6F6), radius = r * 0.11f, center = Offset(leftEyeX - r * 0.05f, eyeY + r * 0.32f))
        }

        // Брови для ANGRY / DEVIL
        if (mood == KolobokMood.ANGRY || mood == KolobokMood.DEVIL) {
            drawLine(ink, Offset(leftEyeX - r * 0.16f, eyeY - r * 0.25f), Offset(leftEyeX + r * 0.14f, eyeY - r * 0.14f), 2.3f, StrokeCap.Round)
            drawLine(ink, Offset(rightEyeX + r * 0.16f, eyeY - r * 0.25f), Offset(rightEyeX - r * 0.14f, eyeY - r * 0.14f), 2.3f, StrokeCap.Round)
        }

        // Рот
        val mouthY = center.y + r * 0.24f
        when (mood) {
            KolobokMood.SAD, KolobokMood.CRY, KolobokMood.ANGRY, KolobokMood.SICK, KolobokMood.THUMBS_DOWN -> {
                drawArc(
                    color = ink,
                    startAngle = 190f,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = Offset(center.x - r * 0.36f, mouthY),
                    size = Size(r * 0.72f, r * 0.34f),
                    style = Stroke(width = 2.3f, cap = StrokeCap.Round)
                )
            }
            KolobokMood.SHOCK, KolobokMood.SLEEP -> {
                drawCircle(color = ink, radius = r * 0.16f, center = Offset(center.x, mouthY + r * 0.08f))
            }
            KolobokMood.KISS -> {
                drawCircle(color = Color(0xFFD81B60), radius = r * 0.13f, center = Offset(center.x + r * 0.06f, mouthY + r * 0.06f))
            }
            KolobokMood.LAUGH, KolobokMood.ROFL, KolobokMood.YAHOO, KolobokMood.DANCE -> {
                drawArc(
                    color = ink,
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(center.x - r * 0.42f, mouthY - r * 0.12f),
                    size = Size(r * 0.84f, r * 0.48f)
                )
            }
            KolobokMood.TONGUE -> {
                drawArc(
                    color = ink,
                    startAngle = 10f,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = Offset(center.x - r * 0.38f, mouthY - r * 0.12f),
                    size = Size(r * 0.76f, r * 0.36f),
                    style = Stroke(width = 2.3f, cap = StrokeCap.Round)
                )
                drawRoundRect(
                    color = Color(0xFFE53935),
                    topLeft = Offset(center.x - r * 0.12f, mouthY + r * 0.06f),
                    size = Size(r * 0.24f, r * 0.28f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
            KolobokMood.SECRET -> {
                drawLine(ink, Offset(center.x - r * 0.26f, mouthY + r * 0.06f), Offset(center.x + r * 0.26f, mouthY + r * 0.06f), 2.3f)
                drawLine(Color(0xFFD32F2F), Offset(center.x, mouthY - r * 0.12f), Offset(center.x, mouthY + r * 0.26f), 3.2f, StrokeCap.Round)
            }
            else -> {
                drawArc(
                    color = ink,
                    startAngle = 12f,
                    sweepAngle = 156f,
                    useCenter = false,
                    topLeft = Offset(center.x - r * 0.40f, mouthY - r * 0.14f),
                    size = Size(r * 0.80f, r * 0.40f),
                    style = Stroke(width = 2.3f, cap = StrokeCap.Round)
                )
            }
        }

        // Дополнительные атрибуты QIP-колобков
        when (mood) {
            KolobokMood.FACEPALM -> {
                drawRoundRect(
                    color = Color(0xFFFFB74D),
                    topLeft = Offset(center.x - r * 0.12f, eyeY - r * 0.22f),
                    size = Size(r * 0.56f, r * 0.46f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
            KolobokMood.THUMBS_UP, KolobokMood.OK -> {
                drawCircle(Color(0xFFFFCA28), radius = r * 0.22f, center = Offset(center.x + r * 0.72f, center.y + r * 0.15f))
                drawLine(Color(0xFFFFCA28), Offset(center.x + r * 0.72f, center.y + r * 0.15f), Offset(center.x + r * 0.72f, center.y - r * 0.25f), 4f, StrokeCap.Round)
            }
            KolobokMood.DRINK, KolobokMood.COFFEE -> {
                val mugColor = if (mood == KolobokMood.DRINK) Color(0xFFFFA000) else Color(0xFF6D4C41)
                drawRoundRect(
                    color = mugColor,
                    topLeft = Offset(center.x + r * 0.48f, center.y + r * 0.02f),
                    size = Size(r * 0.36f, r * 0.44f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
            KolobokMood.IDEA -> {
                drawCircle(Color(0xFFFFF59D), radius = r * 0.20f, center = Offset(center.x + r * 0.72f, center.y - r * 0.65f))
            }
            KolobokMood.HEART, KolobokMood.BROKEN -> {
                drawCircle(Color(0xFFE53935), radius = r * 0.22f, center = Offset(center.x + r * 0.68f, center.y - r * 0.55f))
            }
            else -> {}
        }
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
