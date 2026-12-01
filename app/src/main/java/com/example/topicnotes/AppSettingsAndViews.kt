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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject

enum class ThemeMode(val title: String) {
    SYSTEM("Системная"),
    LIGHT("Светлая"),
    DARK("Тёмная")
}

enum class AccentPalette(val title: String, val primary: Color, val container: Color) {
    BLUE("Синий", Color(0xFF1565C0), Color(0xFFD1E4FF)),
    EMERALD("Изумрудный", Color(0xFF2E7D32), Color(0xFFC8E6C9)),
    AMBER("Янтарный", Color(0xFFEF6C00), Color(0xFFFFE0B2)),
    PURPLE("Фиолетовый", Color(0xFF6A1B9A), Color(0xFFE1BEE7)),
    CRIMSON("Бордовый", Color(0xFFC62828), Color(0xFFFFCDD2)),
    GRAPHITE("Графитовый", Color(0xFF37474F), Color(0xFFCFD8DC))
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
    val accentPalette: AccentPalette = AccentPalette.BLUE,
    val layoutMode: CategoryLayoutMode = CategoryLayoutMode.CLASSIC,
    val fontScale: FontScaleOption = FontScaleOption.NORMAL,
    val visuallyImpairedMode: Boolean = false
)

object AppSettingsStorage {
    private const val PREFS_NAME = "topic_notes_ui_settings"
    private const val KEY_JSON = "settings_v1"

    fun load(context: Context): AppPreferences {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_JSON, null) ?: return AppPreferences()
        return try {
            val obj = JSONObject(raw)
            AppPreferences(
                themeMode = runCatching { ThemeMode.valueOf(obj.optString("themeMode")) }
                    .getOrDefault(ThemeMode.SYSTEM),
                accentPalette = runCatching { AccentPalette.valueOf(obj.optString("accentPalette")) }
                    .getOrDefault(AccentPalette.BLUE),
                layoutMode = runCatching { CategoryLayoutMode.valueOf(obj.optString("layoutMode")) }
                    .getOrDefault(CategoryLayoutMode.CLASSIC),
                fontScale = runCatching { FontScaleOption.valueOf(obj.optString("fontScale")) }
                    .getOrDefault(FontScaleOption.NORMAL),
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
            put("visuallyImpairedMode", prefs.visuallyImpairedMode)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_JSON, obj.toString())
            .apply()
    }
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
                secondary = Color(0xFF00E5FF),
                onSecondary = Color.Black,
                background = Color.Black,
                onBackground = Color.White,
                surface = Color.Black,
                onSurface = Color.White,
                surfaceContainerLow = Color(0xFF121212),
                surfaceContainerLowest = Color(0xFF0A0A0A),
                surfaceContainerHighest = Color(0xFF1E1E1E),
                outline = Color(0xFFFFEA00),
                outlineVariant = Color.White
            )
        } else {
            lightColorScheme(
                primary = Color.Black,
                onPrimary = Color(0xFFFFEA00),
                primaryContainer = Color(0xFFFFF59D),
                onPrimaryContainer = Color.Black,
                secondary = Color(0xFF0D47A1),
                onSecondary = Color.White,
                background = Color.White,
                onBackground = Color.Black,
                surface = Color.White,
                onSurface = Color.Black,
                surfaceContainerLow = Color(0xFFF5F5F5),
                surfaceContainerLowest = Color(0xFFEEEEEE),
                surfaceContainerHighest = Color(0xFFE0E0E0),
                outline = Color.Black,
                outlineVariant = Color.Black
            )
        }
    }

    val accent = prefs.accentPalette
    return if (useDark) {
        darkColorScheme(
            primary = accent.container,
            onPrimary = Color(0xFF101418),
            primaryContainer = accent.primary,
            onPrimaryContainer = Color.White,
            secondaryContainer = accent.primary.copy(alpha = 0.35f)
        )
    } else {
        lightColorScheme(
            primary = accent.primary,
            onPrimary = Color.White,
            primaryContainer = accent.container,
            onPrimaryContainer = Color(0xFF101418),
            secondaryContainer = accent.container.copy(alpha = 0.7f)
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
                                draftPrefs = draftPrefs.copy(
                                    visuallyImpairedMode = !draftPrefs.visuallyImpairedMode,
                                    fontScale = if (!draftPrefs.visuallyImpairedMode && draftPrefs.fontScale == FontScaleOption.NORMAL)
                                        FontScaleOption.LARGE else draftPrefs.fontScale
                                )
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Версия для слабовидящих", fontWeight = FontWeight.Bold)
                            Text(
                                "Максимальный контраст, чёткие контуры и крупные элементы",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = draftPrefs.visuallyImpairedMode,
                            onCheckedChange = { checked ->
                                draftPrefs = draftPrefs.copy(
                                    visuallyImpairedMode = checked,
                                    fontScale = if (checked && draftPrefs.fontScale == FontScaleOption.NORMAL)
                                        FontScaleOption.LARGE else draftPrefs.fontScale
                                )
                            }
                        )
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

                // Тема оформления
                Text("Тема оформления", fontWeight = FontWeight.Bold)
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

                // Акцентный цвет
                if (!draftPrefs.visuallyImpairedMode) {
                    Text("Цветовая схема", fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AccentPalette.entries.forEach { pal ->
                            val isChosen = draftPrefs.accentPalette == pal
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    draftPrefs = draftPrefs.copy(accentPalette = pal)
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(pal.primary)
                                        .border(
                                            width = if (isChosen) 3.dp else 1.dp,
                                            color = if (isChosen) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isChosen) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text(pal.title, fontSize = 10.sp)
                            }
                        }
                    }
                }

                // Размер шрифта
                Text("Размер шрифта", fontWeight = FontWeight.Bold)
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
