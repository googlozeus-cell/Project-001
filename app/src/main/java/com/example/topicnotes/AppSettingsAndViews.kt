package com.example.topicnotes

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject

enum class ThemeMode(val title: String) {
    SYSTEM("Авто"),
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
        title = "Призма",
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
    val helpText: String,
    val family: FontFamily,
    val letterSpacingSp: Float,
    val lineHeightMultiplier: Float
) {
    READABLE_UX(
        title = "Лёгкое чтение",
        helpText = "Гуманистический гротеск с увеличенными интервалами: буквы не слипаются при долгом чтении.",
        family = FontFamily.SansSerif,
        letterSpacingSp = 0.65f,
        lineHeightMultiplier = 1.38f
    ),
    STANDARD(
        title = "Стандартный",
        helpText = "Обычный системный шрифт без дополнительных интервалов.",
        family = FontFamily.SansSerif,
        letterSpacingSp = 0.0f,
        lineHeightMultiplier = 1.22f
    ),
    BOOK_SERIF(
        title = "Книжный",
        helpText = "Шрифт с засечками — удобно для длинных текстовых записей.",
        family = FontFamily.Serif,
        letterSpacingSp = 0.25f,
        lineHeightMultiplier = 1.32f
    ),
    TECHNICAL_MONO(
        title = "Технический",
        helpText = "Моноширинный шрифт: цифры, коды, артикулы и списки ТО выровнены по ширине.",
        family = FontFamily.Monospace,
        letterSpacingSp = 0.15f,
        lineHeightMultiplier = 1.28f
    )
}

enum class FontScaleOption(val title: String, val scale: Float) {
    S80("80%", 0.80f),
    S100("100%", 1.00f),
    S120("120%", 1.20f),
    S140("140%", 1.40f),
    S160("160%", 1.60f)
}

enum class CategoryRowsLimit(val title: String, val maxRows: Int?) {
    ROWS_1("1 строка + список", 1),
    ROWS_2("2 строки + список", 2),
    ROWS_3("3 строки + список", 3),
    UNLIMITED("Все строки", null)
}

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentPalette: AccentPalette = AccentPalette.AQUAMARINE,
    val fontScale: FontScaleOption = FontScaleOption.S100,
    val fontTheme: FontThemeOption = FontThemeOption.READABLE_UX,
    val topicMaxRows: CategoryRowsLimit = CategoryRowsLimit.ROWS_2,
    val subMaxRows: CategoryRowsLimit = CategoryRowsLimit.ROWS_1
)

object AppSettingsStorage {
    private const val PREFS_NAME = "topic_notes_ui_settings"
    private const val KEY_JSON = "settings_v3"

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
                fontScale = runCatching { FontScaleOption.valueOf(obj.optString("fontScale")) }
                    .getOrDefault(FontScaleOption.S100),
                fontTheme = runCatching { FontThemeOption.valueOf(obj.optString("fontTheme")) }
                    .getOrDefault(FontThemeOption.READABLE_UX),
                topicMaxRows = runCatching { CategoryRowsLimit.valueOf(obj.optString("topicMaxRows")) }
                    .getOrDefault(CategoryRowsLimit.ROWS_2),
                subMaxRows = runCatching { CategoryRowsLimit.valueOf(obj.optString("subMaxRows")) }
                    .getOrDefault(CategoryRowsLimit.ROWS_1)
            )
        } catch (_: Exception) {
            AppPreferences()
        }
    }

    fun save(context: Context, prefs: AppPreferences) {
        val obj = JSONObject().apply {
            put("themeMode", prefs.themeMode.name)
            put("accentPalette", prefs.accentPalette.name)
            put("fontScale", prefs.fontScale.name)
            put("fontTheme", prefs.fontTheme.name)
            put("topicMaxRows", prefs.topicMaxRows.name)
            put("subMaxRows", prefs.subMaxRows.name)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_JSON, obj.toString())
            .apply()
    }
}

fun buildAppTypography(prefs: AppPreferences): Typography {
    val activeFont = prefs.fontTheme
    fun style(sizeSp: Float, weight: FontWeight = FontWeight.Normal): TextStyle = TextStyle(
        fontFamily = activeFont.family,
        fontWeight = weight,
        fontSize = sizeSp.sp,
        lineHeight = (sizeSp * activeFont.lineHeightMultiplier).sp,
        letterSpacing = activeFont.letterSpacingSp.sp
    )

    return Typography(
        headlineMedium = style(24f, FontWeight.Bold),
        headlineSmall = style(20f, FontWeight.Bold),
        titleLarge = style(19f, FontWeight.Bold),
        titleMedium = style(16f, FontWeight.SemiBold),
        bodyLarge = style(16f, FontWeight.Normal),
        bodyMedium = style(14f, FontWeight.Normal),
        bodySmall = style(12.5f, FontWeight.Normal),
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
 * Кнопка в стиле текущей темы (с плавным масштабированием вместе со шрифтом)
 */
@Composable
fun ThemeScaledIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    baseSize: Dp = 36.dp,
    buttonScale: Float = 1.0f,
    isActive: Boolean = false
) {
    val actualSize = (baseSize.value * buttonScale.coerceIn(0.8f, 1.5f)).dp
    val bgColor = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest
    val fgColor = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(actualSize * 0.32f),
        color = bgColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = modifier.size(actualSize)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = fgColor,
                modifier = Modifier.size(actualSize * 0.54f)
            )
        }
    }
}

@Composable
private fun HelpQuestionButton(
    helpTitle: String,
    helpBody: String,
    onShowHelp: (String, String) -> Unit
) {
    IconButton(
        onClick = { onShowHelp(helpTitle, helpBody) },
        modifier = Modifier.size(28.dp)
    ) {
        Icon(
            imageVector = Icons.Default.HelpOutline,
            contentDescription = "Справка: $helpTitle",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun AccordionSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    helpTitle: String,
    helpBody: String,
    onShowHelp: (String, String) -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                HelpQuestionButton(
                    helpTitle = helpTitle,
                    helpBody = helpBody,
                    onShowHelp = onShowHelp
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = content
                )
            }
        }
    }
}

/**
 * Гибридная строка элементов (тем или подтем): заданное число строк + выпадающий список «Ещё ▾»
 */
@Composable
fun <T> HybridChipsRow(
    items: List<T>,
    selectedId: String?,
    maxRows: Int?,
    overflowLabel: String,
    idSelector: (T) -> String,
    labelSelector: (T) -> String,
    colorSelector: (T) -> Color,
    iconContent: @Composable (T, Boolean) -> Unit,
    onSelect: (T) -> Unit,
    trailingActions: @Composable RowScope.() -> Unit = {}
) {
    if (items.isEmpty()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            trailingActions()
        }
        return
    }

    val perRowEstimate = 3
    val visibleCount = if (maxRows == null) items.size else (maxRows * perRowEstimate).coerceAtLeast(1)
    val hasOverflow = maxRows != null && items.size > visibleCount
    val visibleItems = if (hasOverflow) items.take(visibleCount) else items
    val hiddenItems = if (hasOverflow) items.drop(visibleCount) else emptyList()

    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val rows = if (maxRows == null) {
            visibleItems.chunked(perRowEstimate)
        } else {
            visibleItems.chunked(perRowEstimate).take(maxRows)
        }

        rows.forEachIndexed { rowIdx, rowList ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                rowList.forEach { item ->
                    val isSelected = idSelector(item) == selectedId
                    val accent = colorSelector(item)
                    Surface(
                        onClick = { onSelect(item) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                            }
                            iconContent(item, isSelected)
                            Text(
                                text = labelSelector(item),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                val isLastRow = rowIdx == rows.lastIndex
                if (isLastRow) {
                    if (hiddenItems.isNotEmpty()) {
                        Box {
                            FilterChip(
                                selected = hiddenItems.any { idSelector(it) == selectedId },
                                onClick = { menuExpanded = true },
                                label = { Text("$overflowLabel (${hiddenItems.size}) ▾") },
                                leadingIcon = {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            )
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                hiddenItems.forEach { hidden ->
                                    DropdownMenuItem(
                                        text = { Text(labelSelector(hidden)) },
                                        onClick = {
                                            menuExpanded = false
                                            onSelect(hidden)
                                        }
                                    )
                                }
                            }
                        }
                    }
                    trailingActions()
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

    var expStyle by remember { mutableStateOf(true) }
    var expNav by remember { mutableStateOf(false) }
    var expSecurity by remember { mutableStateOf(false) }
    var expBackup by remember { mutableStateOf(false) }

    var helpDialogData by remember { mutableStateOf<Pair<String, String>?>(null) }

    var lockConfig by remember { mutableStateOf(AppLockManager.getConfig(context)) }
    var pinInput by remember { mutableStateOf("") }
    var pinStatus by remember { mutableStateOf<String?>(null) }
    val biometricAvailable = remember { AppLockManager.canUseBiometric(context) }

    if (helpDialogData != null) {
        val (hTitle, hBody) = helpDialogData!!
        AlertDialog(
            onDismissRequest = { helpDialogData = null },
            title = { Text(hTitle, fontWeight = FontWeight.Bold) },
            text = { Text(hBody) },
            confirmButton = {
                TextButton(onClick = { helpDialogData = null }) { Text("Понятно") }
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Настройки", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AccordionSection(
                    title = "Шрифты, масштаб и цвета",
                    expanded = expStyle,
                    onToggle = { expStyle = !expStyle },
                    helpTitle = "Шрифты, масштаб и цвета",
                    helpBody = "Масштаб меняет размер текста и пропорционально размер кнопок. Цветовая тема окрашивает фон, карточки и элементы управления.",
                    onShowHelp = { t, b -> helpDialogData = t to b }
                ) {
                    Text("Режим темы", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemeMode.entries.forEach { tMode ->
                            FilterChip(
                                selected = draftPrefs.themeMode == tMode,
                                onClick = { draftPrefs = draftPrefs.copy(themeMode = tMode) },
                                label = { Text(tMode.title, maxLines = 1) }
                            )
                        }
                    }

                    Text("Палитра", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AccentPalette.entries.forEach { pal ->
                            val chosen = draftPrefs.accentPalette == pal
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
                                        .background(Brush.linearGradient(listOf(pal.primary, pal.secondary)))
                                        .border(
                                            width = if (chosen) 2.5.dp else 1.dp,
                                            color = if (chosen) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (chosen) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(pal.title.substringBefore(" "), fontSize = 10.sp, maxLines = 1)
                            }
                        }
                    }

                    Text("Шрифт", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FontThemeOption.entries.forEach { fTheme ->
                            val selected = draftPrefs.fontTheme == fTheme
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { draftPrefs = draftPrefs.copy(fontTheme = fTheme) }
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { draftPrefs = draftPrefs.copy(fontTheme = fTheme) }
                                )
                                Text(
                                    text = fTheme.title,
                                    fontFamily = fTheme.family,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                                HelpQuestionButton(
                                    helpTitle = fTheme.title,
                                    helpBody = fTheme.helpText,
                                    onShowHelp = { t, b -> helpDialogData = t to b }
                                )
                            }
                        }
                    }

                    Text("Масштаб (текст и кнопки)", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FontScaleOption.entries.forEach { opt ->
                            FilterChip(
                                selected = draftPrefs.fontScale == opt,
                                onClick = { draftPrefs = draftPrefs.copy(fontScale = opt) },
                                label = { Text(opt.title, maxLines = 1) }
                            )
                        }
                    }
                }

                AccordionSection(
                    title = "Строки тем и разделов",
                    expanded = expNav,
                    onToggle = { expNav = !expNav },
                    helpTitle = "Строки тем и разделов",
                    helpBody = "Выберите лимит строк (1–3 или все). Лишние темы и разделы автоматически собираются в выпадающий список «Ещё ▾».",
                    onShowHelp = { t, b -> helpDialogData = t to b }
                ) {
                    Text("Строк для тем", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CategoryRowsLimit.entries.forEach { lim ->
                            FilterChip(
                                selected = draftPrefs.topicMaxRows == lim,
                                onClick = { draftPrefs = draftPrefs.copy(topicMaxRows = lim) },
                                label = { Text(lim.title, maxLines = 1) }
                            )
                        }
                    }

                    Text("Строк для разделов", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CategoryRowsLimit.entries.forEach { lim ->
                            FilterChip(
                                selected = draftPrefs.subMaxRows == lim,
                                onClick = { draftPrefs = draftPrefs.copy(subMaxRows = lim) },
                                label = { Text(lim.title, maxLines = 1) }
                            )
                        }
                    }
                }

                AccordionSection(
                    title = "Защита (PIN и биометрия)",
                    expanded = expSecurity,
                    onToggle = { expSecurity = !expSecurity },
                    helpTitle = "Защита входа",
                    helpBody = "PIN хранится в виде SHA-256 хеша с солью. Можно включить отпечаток пальца/биометрию и блокировку при сворачивании.",
                    onShowHelp = { t, b -> helpDialogData = t to b }
                ) {
                    Text(
                        text = if (lockConfig.isPinEnabled) "PIN активен" else "PIN не задан",
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { raw ->
                            pinInput = raw.filter { it.isDigit() }.take(6)
                            pinStatus = null
                        },
                        label = { Text("PIN (4–6 цифр)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (pinInput.length in 4..6) {
                                    AppLockManager.setPin(context, pinInput)
                                    lockConfig = AppLockManager.getConfig(context)
                                    pinInput = ""
                                    pinStatus = "PIN сохранён"
                                    onLockConfigChanged()
                                } else {
                                    pinStatus = "Нужно 4–6 цифр"
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (lockConfig.isPinEnabled) "Сменить" else "Задать")
                        }
                        if (lockConfig.isPinEnabled) {
                            OutlinedButton(
                                onClick = {
                                    AppLockManager.clearPin(context)
                                    lockConfig = AppLockManager.getConfig(context)
                                    pinInput = ""
                                    pinStatus = "PIN отключён"
                                    onLockConfigChanged()
                                }
                            ) {
                                Text("Сброс")
                            }
                        }
                    }
                    if (pinStatus != null) {
                        Text(pinStatus!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    if (lockConfig.isPinEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Биометрия", modifier = Modifier.weight(1f))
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
                            Text("Блокировать в фоне", modifier = Modifier.weight(1f))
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

                AccordionSection(
                    title = "Резервная копия ZIP",
                    expanded = expBackup,
                    onToggle = { expBackup = !expBackup },
                    helpTitle = "Резервная копия ZIP",
                    helpBody = "Сохраняет все темы, разделы, заметки и прикреплённые фото в единый ZIP-архив для переноса или восстановления.",
                    onShowHelp = { t, b -> helpDialogData = t to b }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = onExportBackup, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Экспорт", maxLines = 1)
                        }
                        OutlinedButton(onClick = onImportBackup, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Импорт", maxLines = 1)
                        }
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
