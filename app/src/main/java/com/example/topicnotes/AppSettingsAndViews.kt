package com.example.topicnotes

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject

enum class ThemeMode(val title: String) {
    SYSTEM("Системная"),
    LIGHT("Светлая"),
    DARK("Тёмная")
}

enum class AccentPalette(
    val title: String,
    val primary: Color,
    val secondary: Color,
    val lightBg: Color,
    val lightSurface: Color,
    val lightContainer: Color,
    val darkBg: Color,
    val darkSurface: Color,
    val darkContainer: Color
) {
    AQUAMARINE(
        title = "Аквамарин (#85CED1)",
        primary = Color(0xFF1F7A7E),
        secondary = Color(0xFF85CED1),
        lightBg = Color(0xFFF0F9F9),
        lightSurface = Color(0xFFE1F3F4),
        lightContainer = Color(0xFFBCE6E8),
        darkBg = Color(0xFF0C1819),
        darkSurface = Color(0xFF142729),
        darkContainer = Color(0xFF1F4E51)
    ),
    PRISM_GLASS(
        title = "Призма (Стекло)",
        primary = Color(0xFF00897B),
        secondary = Color(0xFF7E57C2),
        lightBg = Color(0xFFF3F6FB),
        lightSurface = Color(0xFFE6ECF7),
        lightContainer = Color(0xFFD6E4FF),
        darkBg = Color(0xFF0E121B),
        darkSurface = Color(0xFF182030),
        darkContainer = Color(0xFF283552)
    ),
    EMERALD(
        title = "Изумруд",
        primary = Color(0xFF2E7D32),
        secondary = Color(0xFF66BB6A),
        lightBg = Color(0xFFF1F8F2),
        lightSurface = Color(0xFFE2F1E5),
        lightContainer = Color(0xFFC8E6C9),
        darkBg = Color(0xFF0D1910),
        darkSurface = Color(0xFF16281B),
        darkContainer = Color(0xFF214A2C)
    ),
    AMBER(
        title = "Янтарь",
        primary = Color(0xFFD84315),
        secondary = Color(0xFFFFA726),
        lightBg = Color(0xFFFFF8F1),
        lightSurface = Color(0xFFFFEDD9),
        lightContainer = Color(0xFFFFCC80),
        darkBg = Color(0xFF1C130C),
        darkSurface = Color(0xFF2B1D13),
        darkContainer = Color(0xFF54351E)
    ),
    PURPLE(
        title = "Лаванда",
        primary = Color(0xFF6A1B9A),
        secondary = Color(0xFFAB47BC),
        lightBg = Color(0xFFF8F3FC),
        lightSurface = Color(0xFFEDE2F7),
        lightContainer = Color(0xFFE1BEE7),
        darkBg = Color(0xFF160E1E),
        darkSurface = Color(0xFF231630),
        darkContainer = Color(0xFF42275C)
    ),
    GRAPHITE(
        title = "Графит",
        primary = Color(0xFF37474F),
        secondary = Color(0xFF78909C),
        lightBg = Color(0xFFF4F6F8),
        lightSurface = Color(0xFFE6EAEE),
        lightContainer = Color(0xFFCFD8DC),
        darkBg = Color(0xFF101316),
        darkSurface = Color(0xFF1B2025),
        darkContainer = Color(0xFF2F3942)
    )
}

enum class FontThemeOption(
    val title: String,
    val description: String,
    val family: FontFamily,
    val letterSpacingSp: Float,
    val lineHeightMultiplier: Float
) {
    STANDARD(
        title = "Стандартный (Гротеск)",
        description = "Классический системный шрифт без засечек",
        family = FontFamily.SansSerif,
        letterSpacingSp = 0.0f,
        lineHeightMultiplier = 1.2f
    ),
    READABLE_UX(
        title = "Лёгкое чтение (UX-стандарт)",
        description = "Увеличенные интервалы между буквами и строками, снижает усталость глаз",
        family = FontFamily.SansSerif,
        letterSpacingSp = 0.65f,
        lineHeightMultiplier = 1.38f
    ),
    BOOK_SERIF(
        title = "Книжный (С засечками)",
        description = "Спокойный шрифт для длинных текстовых записей",
        family = FontFamily.Serif,
        letterSpacingSp = 0.25f,
        lineHeightMultiplier = 1.32f
    ),
    TECHNICAL_MONO(
        title = "Технический (Моноширинный)",
        description = "Чёткое разделение цифр, кодов и списков ТО",
        family = FontFamily.Monospace,
        letterSpacingSp = 0.15f,
        lineHeightMultiplier = 1.28f
    ),
    LOW_VISION_CLEAR(
        title = "Для слабовидящих (Широкий)",
        description = "Максимальный трекинг и межстрочный интервал против слипания букв",
        family = FontFamily.SansSerif,
        letterSpacingSp = 1.15f,
        lineHeightMultiplier = 1.48f
    )
}

enum class CategoryLayoutMode(val title: String, val subtitle: String) {
    CLASSIC("Классический", "Первоначальный вариант: верхние ленты и список"),
    TILES("Плитка", "Сетка крупных карточек для категорий и заметок"),
    CAROUSEL("Круговая карусель", "Листаемая карусель тем и круглые значки разделов"),
    FLOWCHART("Функциональная схема", "Дерево связей: Тема → Раздел → Ветки заметок")
}

enum class FontScaleOption(val title: String, val scale: Float) {
    SMALL("Компактный (85%)", 0.85f),
    NORMAL("Стандартный (100%)", 1.0f),
    LARGE("Крупный (120%)", 1.2f),
    XLARGE("Максимальный (140%)", 1.4f)
}

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentPalette: AccentPalette = AccentPalette.AQUAMARINE,
    val layoutMode: CategoryLayoutMode = CategoryLayoutMode.CLASSIC,
    val fontScale: FontScaleOption = FontScaleOption.NORMAL,
    val fontTheme: FontThemeOption = FontThemeOption.READABLE_UX,
    val visuallyImpairedMode: Boolean = false
)

object AppSettingsStorage {
    private const val PREFS_NAME = "topic_notes_ui_settings"
    private const val KEY_JSON = "settings_v2"

    fun load(context: Context): AppPreferences {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_JSON, null) ?: return AppPreferences()
        return try {
            val obj = JSONObject(raw)
            AppPreferences(
                themeMode = runCatching { ThemeMode.valueOf(obj.optString("themeMode")) }
                    .getOrDefault(ThemeMode.SYSTEM),
                accentPalette = runCatching { AccentPalette.valueOf(obj.optString("accentPalette")) }
                    .getOrDefault(AccentPalette.AQUAMARINE),
                layoutMode = runCatching { CategoryLayoutMode.valueOf(obj.optString("layoutMode")) }
                    .getOrDefault(CategoryLayoutMode.CLASSIC),
                fontScale = runCatching { FontScaleOption.valueOf(obj.optString("fontScale")) }
                    .getOrDefault(FontScaleOption.NORMAL),
                fontTheme = runCatching { FontThemeOption.valueOf(obj.optString("fontTheme")) }
                    .getOrDefault(FontThemeOption.READABLE_UX),
                visuallyImpairedMode = obj.optBoolean("visuallyImpairedMode", false)
            )
        } catch (_: Exception) {
            AppPreferences()
        }
    }

    fun save(context: Context, prefs: AppPreferences) {
        val obj = JSONObject().apply {
            put("themeMode", prefs.themeMode.name)
            put("accentPalette", prefs.accentPalette.name)
            put("layoutMode", prefs.layoutMode.name)
            put("fontScale", prefs.fontScale.name)
            put("fontTheme", prefs.fontTheme.name)
            put("visuallyImpairedMode", prefs.visuallyImpairedMode)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_JSON, obj.toString())
            .apply()
    }
}

fun buildAppTypography(prefs: AppPreferences): Typography {
    val activeFont = if (prefs.visuallyImpairedMode && prefs.fontTheme == FontThemeOption.STANDARD) {
        FontThemeOption.LOW_VISION_CLEAR
    } else {
        prefs.fontTheme
    }
    val weightBoost = if (prefs.visuallyImpairedMode) FontWeight.SemiBold else FontWeight.Normal

    fun style(sizeSp: Float, baseWeight: FontWeight = weightBoost): TextStyle = TextStyle(
        fontFamily = activeFont.family,
        fontWeight = baseWeight,
        fontSize = sizeSp.sp,
        lineHeight = (sizeSp * activeFont.lineHeightMultiplier).sp,
        letterSpacing = activeFont.letterSpacingSp.sp
    )

    return Typography(
        headlineMedium = style(24f, FontWeight.Bold),
        headlineSmall = style(20f, FontWeight.Bold),
        titleLarge = style(19f, FontWeight.Bold),
        titleMedium = style(16f, FontWeight.SemiBold),
        bodyLarge = style(16f, weightBoost),
        bodyMedium = style(14f, weightBoost),
        bodySmall = style(12.5f, weightBoost),
        labelLarge = style(14f, FontWeight.SemiBold),
        labelMedium = style(12f, FontWeight.Medium),
        labelSmall = style(11f, FontWeight.Medium)
    )
}

fun buildAppColorScheme(prefs: AppPreferences, isSystemDark: Boolean): ColorScheme {
    val useDark = when (prefs.themeMode) {
        ThemeMode.SYSTEM -> isSystemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    if (prefs.visuallyImpairedMode) {
        return if (useDark) {
            darkColorScheme(
                primary = Color(0xFFFFEA00),
                onPrimary = Color.Black,
                primaryContainer = Color(0xFF332E00),
                onPrimaryContainer = Color(0xFFFFEA00),
                secondary = Color(0xFF85CED1),
                onSecondary = Color.Black,
                secondaryContainer = Color(0xFF19383A),
                onSecondaryContainer = Color(0xFF85CED1),
                background = Color.Black,
                onBackground = Color.White,
                surface = Color.Black,
                onSurface = Color.White,
                surfaceContainerLow = Color(0xFF121212),
                surfaceContainerLowest = Color(0xFF0A0A0A),
                surfaceContainerHighest = Color(0xFF1F1F1F),
                outline = Color(0xFFFFEA00),
                outlineVariant = Color.White
            )
        } else {
            // Тёплый антибликовый кремовый фон (#FFFDF5) и угольно-чёрный текст (#0D0D0D) — контраст > 18:1
            lightColorScheme(
                primary = Color(0xFF0D0D0D),
                onPrimary = Color(0xFFFFEA00),
                primaryContainer = Color(0xFFFFF176),
                onPrimaryContainer = Color(0xFF0D0D0D),
                secondary = Color(0xFF005B60),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFBCE6E8),
                onSecondaryContainer = Color(0xFF0D0D0D),
                background = Color(0xFFFFFDF5),
                onBackground = Color(0xFF0D0D0D),
                surface = Color(0xFFFFFDF5),
                onSurface = Color(0xFF0D0D0D),
                surfaceContainerLow = Color(0xFFF4EFE0),
                surfaceContainerLowest = Color(0xFFEBE4D0),
                surfaceContainerHighest = Color(0xFFE0D7BE),
                outline = Color(0xFF0D0D0D),
                outlineVariant = Color(0xFF0D0D0D)
            )
        }
    }

    val pal = prefs.accentPalette
    return if (useDark) {
        darkColorScheme(
            primary = pal.secondary,
            onPrimary = Color(0xFF081416),
            primaryContainer = pal.darkContainer,
            onPrimaryContainer = Color.White,
            secondary = pal.secondary,
            secondaryContainer = pal.darkContainer.copy(alpha = 0.85f),
            onSecondaryContainer = Color.White,
            background = pal.darkBg,
            onBackground = Color(0xFFEAF4F5),
            surface = pal.darkBg,
            onSurface = Color(0xFFEAF4F5),
            surfaceContainerLow = pal.darkSurface,
            surfaceContainerLowest = pal.darkBg,
            surfaceContainerHighest = pal.darkContainer
        )
    } else {
        lightColorScheme(
            primary = pal.primary,
            onPrimary = Color.White,
            primaryContainer = pal.lightContainer,
            onPrimaryContainer = Color(0xFF0D1F22),
            secondary = pal.secondary,
            secondaryContainer = pal.lightSurface,
            onSecondaryContainer = Color(0xFF0D1F22),
            background = pal.lightBg,
            onBackground = Color(0xFF102022),
            surface = pal.lightBg,
            onSurface = Color(0xFF102022),
            surfaceContainerLow = pal.lightSurface,
            surfaceContainerLowest = Color.White,
            surfaceContainerHighest = pal.lightContainer
        )
    }
}

/**
 * Глянцевая кнопка в стиле Liquid Prism Glass (по мотивам приложенного референса)
 */
@Composable
fun PrismGlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    isActive: Boolean = false
) {
    val prismBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF00C896),
            Color(0xFF85CED1),
            Color(0xFF5C6BC0),
            Color(0xFFD81B60)
        ),
        start = Offset(0f, 0f),
        end = Offset(110f, 110f)
    )
    val glassHighlight = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.55f),
            Color.Transparent
        )
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .shadow(elevation = if (isActive) 6.dp else 3.dp, shape = CircleShape)
            .clip(CircleShape)
            .background(if (isActive) prismBrush else Brush.linearGradient(
                listOf(
                    MaterialTheme.colorScheme.surfaceContainerHighest,
                    MaterialTheme.colorScheme.surfaceContainerLow
                )
            ))
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.75f), Color(0xFF85CED1).copy(alpha = 0.5f))
                ),
                shape = CircleShape
            )
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(glassHighlight)
        )
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isActive) Color.White else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

@Composable
fun CarouselCategoriesHeader(
    topics: List<Topic>,
    currentTopic: Topic?,
    currentSub: Subcategory?,
    onSelectTopic: (Topic) -> Unit,
    onSelectSub: (Subcategory) -> Unit,
    onAddSub: () -> Unit,
    onEditSub: (Subcategory) -> Unit,
    onDeleteSub: (Subcategory) -> Unit
) {
    val context = LocalContext.current
    if (topics.isEmpty()) return

    val initialPage = topics.indexOfFirst { it.id == currentTopic?.id }.coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { topics.size })

    LaunchedEffect(currentTopic?.id) {
        val targetIdx = topics.indexOfFirst { it.id == currentTopic?.id }
        if (targetIdx >= 0 && targetIdx != pagerState.currentPage) {
            pagerState.animateScrollToPage(targetIdx)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        val pageTopic = topics.getOrNull(pagerState.currentPage)
        if (pageTopic != null && pageTopic.id != currentTopic?.id) {
            onSelectTopic(pageTopic)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 48.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val topic = topics[page]
            val isSelected = topic.id == currentTopic?.id
            val topicBmp = remember(topic.imageFileName) {
                LocalMediaStorage.loadImageBitmap(context, topic.imageFileName)
            }
            Card(
                onClick = { onSelectTopic(topic) },
                shape = RoundedCornerShape(18.dp),
                border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected)
                        MaterialTheme.colorScheme.primaryContainer
                    else
                        MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(topic.iconType.accent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (topicBmp != null) {
                            Image(
                                bitmap = topicBmp,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = topic.iconType.toImageVector(),
                                contentDescription = null,
                                tint = topic.iconType.accent
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(topic.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "Разделов: ${topic.subcategories.size} · Заметок: ${topic.subcategories.sumOf { it.notes.size }}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        if (currentTopic != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                currentTopic.subcategories.forEach { sub ->
                    val isSubSelected = sub.id == currentSub?.id
                    val subBmp = remember(sub.imageFileName) {
                        LocalMediaStorage.loadImageBitmap(context, sub.imageFileName)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(74.dp)
                            .clickable { onSelectSub(sub) }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSubSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                                .border(
                                    width = if (isSubSelected) 2.dp else 1.dp,
                                    color = if (isSubSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (subBmp != null) {
                                Image(
                                    bitmap = subBmp,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = "${sub.notes.size}",
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSubSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = sub.name,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSubSelected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                IconButton(onClick = onAddSub) {
                    Icon(Icons.Default.AddCircleOutline, contentDescription = "Добавить раздел")
                }
                if (currentSub != null) {
                    IconButton(onClick = { onEditSub(currentSub) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Изменить раздел", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onDeleteSub(currentSub) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Удалить раздел", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun TilesCategoriesHeader(
    topics: List<Topic>,
    currentTopic: Topic?,
    currentSub: Subcategory?,
    onSelectTopic: (Topic) -> Unit,
    onSelectSub: (Subcategory) -> Unit,
    onAddSub: () -> Unit,
    onEditSub: (Subcategory) -> Unit,
    onDeleteSub: (Subcategory) -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        topics.chunked(3).forEach { rowTopics ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowTopics.forEach { topic ->
                    val isSelected = topic.id == currentTopic?.id
                    val topicBmp = remember(topic.imageFileName) {
                        LocalMediaStorage.loadImageBitmap(context, topic.imageFileName)
                    }
                    Surface(
                        onClick = { onSelectTopic(topic) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (topicBmp != null) {
                                Image(
                                    bitmap = topicBmp,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(26.dp).clip(CircleShape)
                                )
                            } else {
                                Icon(
                                    topic.iconType.toImageVector(),
                                    contentDescription = null,
                                    tint = topic.iconType.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Text(
                                topic.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                repeat(3 - rowTopics.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        if (currentTopic != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                currentTopic.subcategories.forEach { sub ->
                    val isSelected = sub.id == currentSub?.id
                    Surface(
                        onClick = { onSelectSub(sub) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
                    ) {
                        Text(
                            text = "${sub.name} (${sub.notes.size})",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
                IconButton(onClick = onAddSub, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.AddCircleOutline, contentDescription = "Добавить", modifier = Modifier.size(18.dp))
                }
                if (currentSub != null) {
                    IconButton(onClick = { onEditSub(currentSub) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Изменить", modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { onDeleteSub(currentSub) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Удалить", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun FlowchartNodeConnector(accent: Color) {
    Canvas(
        modifier = Modifier
            .width(24.dp)
            .height(44.dp)
    ) {
        val midX = size.width * 0.5f
        drawLine(
            color = accent,
            start = Offset(midX, 0f),
            end = Offset(midX, size.height),
            strokeWidth = 3f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 4f), 0f)
        )
        drawLine(
            color = accent,
            start = Offset(midX, size.height * 0.5f),
            end = Offset(size.width, size.height * 0.5f),
            strokeWidth = 3f
        )
    }
}

@Composable
fun SettingsDialog(
    currentPrefs: AppPreferences,
    onDismiss: () -> Unit,
    onSave: (AppPreferences) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onLockConfigChanged: () -> Unit
) {
    val context = LocalContext.current
    var draftPrefs by remember(currentPrefs) { mutableStateOf(currentPrefs) }
    var lockConfig by remember { mutableStateOf(AppLockManager.getConfig(context)) }
    var pinInput by remember { mutableStateOf("") }
    var pinStatus by remember { mutableStateOf<String?>(null) }
    val biometricAvailable = remember { AppLockManager.canUseBiometric(context) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Настройки приложения", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Режим для слабовидящих
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val nextVi = !draftPrefs.visuallyImpairedMode
                                draftPrefs = draftPrefs.copy(
                                    visuallyImpairedMode = nextVi,
                                    fontScale = if (nextVi && draftPrefs.fontScale == FontScaleOption.NORMAL)
                                        FontScaleOption.LARGE else draftPrefs.fontScale,
                                    fontTheme = if (nextVi) FontThemeOption.LOW_VISION_CLEAR else draftPrefs.fontTheme
                                )
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Версия для слабовидящих", fontWeight = FontWeight.Bold)
                            Text(
                                "Контраст AAA (кремовый/чёрный или чёрно-жёлтый), широкий шрифт и контуры",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = draftPrefs.visuallyImpairedMode,
                            onCheckedChange = { checked ->
                                draftPrefs = draftPrefs.copy(
                                    visuallyImpairedMode = checked,
                                    fontScale = if (checked && draftPrefs.fontScale == FontScaleOption.NORMAL)
                                        FontScaleOption.LARGE else draftPrefs.fontScale,
                                    fontTheme = if (checked) FontThemeOption.LOW_VISION_CLEAR else draftPrefs.fontTheme
                                )
                            }
                        )
                    }
                }

                // Темы шрифтов (по исследованиям читаемости)
                Text("Стиль шрифта и интервалы", fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FontThemeOption.entries.forEach { fTheme ->
                        val selected = draftPrefs.fontTheme == fTheme
                        Surface(
                            onClick = { draftPrefs = draftPrefs.copy(fontTheme = fTheme) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { draftPrefs = draftPrefs.copy(fontTheme = fTheme) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = fTheme.title,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = fTheme.family,
                                        letterSpacing = fTheme.letterSpacingSp.sp
                                    )
                                    Text(fTheme.description, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                // Размер шрифта
                Text("Масштаб шрифта", fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FontScaleOption.entries.forEach { opt ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { draftPrefs = draftPrefs.copy(fontScale = opt) }
                        ) {
                            RadioButton(
                                selected = draftPrefs.fontScale == opt,
                                onClick = { draftPrefs = draftPrefs.copy(fontScale = opt) }
                            )
                            Text(opt.title)
                        }
                    }
                }

                // Тема оформления
                Text("Режим светлой / тёмной темы", fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ThemeMode.entries.forEach { tMode ->
                        FilterChip(
                            selected = draftPrefs.themeMode == tMode,
                            onClick = { draftPrefs = draftPrefs.copy(themeMode = tMode) },
                            label = { Text(tMode.title, fontSize = 12.sp) }
                        )
                    }
                }

                // Цветовая палитра всего интерфейса
                if (!draftPrefs.visuallyImpairedMode) {
                    Text("Цветовая тема интерфейса", fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AccentPalette.entries.forEach { pal ->
                            val isChosen = draftPrefs.accentPalette == pal
                            Surface(
                                onClick = { draftPrefs = draftPrefs.copy(accentPalette = pal) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = if (isChosen) 2.dp else 1.dp,
                                    color = if (isChosen) pal.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                color = if (isChosen) pal.lightContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(listOf(pal.primary, pal.secondary))
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isChosen) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(pal.title, fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                    }
                }

                // Представление категорий и заметок
                Text("Представление категорий и заметок", fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CategoryLayoutMode.entries.forEach { mode ->
                        val selected = draftPrefs.layoutMode == mode
                        Surface(
                            onClick = { draftPrefs = draftPrefs.copy(layoutMode = mode) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { draftPrefs = draftPrefs.copy(layoutMode = mode) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mode.title, fontWeight = FontWeight.SemiBold)
                                    Text(mode.subtitle, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                // Безопасность: PIN-код и биометрия
                Text("Безопасность", fontWeight = FontWeight.Bold)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (lockConfig.isPinEnabled) "PIN-код установлен" else "PIN-код не задан",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { raw ->
                                pinInput = raw.filter { it.isDigit() }.take(6)
                                pinStatus = null
                            },
                            label = { Text("Новый PIN (4–6 цифр)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    if (pinInput.length in 4..6) {
                                        AppLockManager.setPin(context, pinInput)
                                        lockConfig = AppLockManager.getConfig(context)
                                        pinInput = ""
                                        pinStatus = "PIN-код сохранён"
                                        onLockConfigChanged()
                                    } else {
                                        pinStatus = "Введите от 4 до 6 цифр"
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (lockConfig.isPinEnabled) "Сменить PIN" else "Задать PIN")
                            }

                            if (lockConfig.isPinEnabled) {
                                OutlinedButton(
                                    onClick = {
                                        AppLockManager.clearPin(context)
                                        lockConfig = AppLockManager.getConfig(context)
                                        pinInput = ""
                                        pinStatus = "PIN-код отключён"
                                        onLockConfigChanged()
                                    }
                                ) {
                                    Text("Отключить")
                                }
                            }
                        }

                        if (pinStatus != null) {
                            Text(
                                text = pinStatus!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (lockConfig.isPinEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Вход по биометрии", fontWeight = FontWeight.Medium)
                                    Text(
                                        if (biometricAvailable) "Отпечаток пальца или разблокировка лицом"
                                        else "Биометрия недоступна на этом устройстве",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Switch(
                                    checked = lockConfig.isBiometricEnabled,
                                    enabled = biometricAvailable,
                                    onCheckedChange = { checked ->
                                        AppLockManager.setBiometricEnabled(context, checked)
                                        lockConfig = AppLockManager.getConfig(context)
                                        onLockConfigChanged()
                                    }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Блокировать при сворачивании", fontWeight = FontWeight.Medium)
                                    Text(
                                        "Запрашивать вход при возврате из других приложений",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Switch(
                                    checked = lockConfig.lockOnBackground,
                                    onCheckedChange = { checked ->
                                        AppLockManager.setLockOnBackground(context, checked)
                                        lockConfig = AppLockManager.getConfig(context)
                                        onLockConfigChanged()
                                    }
                                )
                            }
                        }
                    }
                }

                // Резервное копирование и восстановление
                Text("Резервная копия данных", fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onExportBackup,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Экспорт ZIP", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onImportBackup,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Импорт ZIP", maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(draftPrefs) }) {
                Text("Применить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}
