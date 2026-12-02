package com.example.topicnotes

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.Settings
import android.widget.NumberPicker
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

const val REMINDER_CHANNEL_ID = "notes_reminders_channel"

enum class TopicIconType(val label: String, val accent: Color) {
    CAR("Машина", Color(0xFF1E88E5)),
    GARAGE("Гараж", Color(0xFF546E7A)),
    HOME("Дом", Color(0xFF43A047)),
    BUILD("Ремонт", Color(0xFFFB8C00)),
    LIST("Список", Color(0xFF8E24AA)),
    STAR("Важное", Color(0xFFE53935));

    fun toImageVector(): ImageVector = when (this) {
        CAR -> Icons.Default.DirectionsCar
        GARAGE -> Icons.Default.Build
        HOME -> Icons.Default.Home
        BUILD -> Icons.Default.Handyman
        LIST -> Icons.Default.FormatListBulleted
        STAR -> Icons.Default.Star
    }
}

data class NoteItem(
    val id: String,
    val text: String,
    val createdAt: Long,
    val isDone: Boolean = false,
    val isPinned: Boolean = false,
    val reminderAt: Long? = null,
    val imageFileName: String? = null
)

data class Subcategory(
    val id: String,
    val name: String,
    val imageFileName: String? = null,
    val notes: List<NoteItem> = emptyList()
)

data class Topic(
    val id: String,
    val title: String,
    val iconType: TopicIconType,
    val imageFileName: String? = null,
    val subcategories: List<Subcategory>
)

object DraftStorage {
    private const val PREFS_NAME = "notes_live_drafts"

    fun saveDraft(context: Context, subId: String, text: String, imageName: String?, reminder: Long?) {
        if (subId.isBlank()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val obj = JSONObject().apply {
            put("text", text)
            if (imageName != null) put("img", imageName)
            if (reminder != null) put("rem", reminder)
        }
        prefs.edit().putString("draft_$subId", obj.toString()).apply()
    }

    fun loadDraft(context: Context, subId: String): Triple<String, String?, Long?> {
        if (subId.isBlank()) return Triple("", null, null)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("draft_$subId", null) ?: return Triple("", null, null)
        return try {
            val obj = JSONObject(raw)
            val text = obj.optString("text", "")
            val img = if (obj.has("img") && !obj.isNull("img")) obj.optString("img") else null
            val rem = if (obj.has("rem") && !obj.isNull("rem")) obj.optLong("rem") else null
            Triple(text, img, rem)
        } catch (_: Exception) {
            Triple("", null, null)
        }
    }

    fun clearDraft(context: Context, subId: String) {
        if (subId.isBlank()) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove("draft_$subId")
            .apply()
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("extra_title") ?: "Напоминание из «Моих заметок»"
        val body = intent.getStringExtra("extra_body") ?: ""
        val notifId = intent.getIntExtra(
            "extra_notif_id",
            (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
        )
        showNoteNotification(context, title, body, notifId)
    }
}

fun showNoteNotification(
    context: Context,
    title: String,
    body: String,
    notifId: Int = (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
) {
    ensureNotificationChannel(context)
    val openIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pendingIntent = PendingIntent.getActivity(
        context,
        notifId,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val builder = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_popup_reminder)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_ALARM)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)

    val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

    if (hasPermission) {
        try {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        } catch (_: SecurityException) {
        }
    }
}

fun ensureNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            REMINDER_CHANNEL_ID,
            "Напоминания о заметках",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Уведомления по дате и времени из приложения «Мои заметки»"
            enableVibration(true)
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(channel)
    }
}

fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        try {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return
        } catch (_: Exception) {
        }
    }
    openAppSettings(context)
}

fun openAppSettings(context: Context) {
    try {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Откройте настройки приложения вручную", Toast.LENGTH_SHORT).show()
    }
}

fun scheduleNoteReminder(
    context: Context,
    note: NoteItem,
    topicTitle: String,
    subName: String
): Boolean {
    val triggerAt = note.reminderAt ?: return false
    ensureNotificationChannel(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val reqCode = note.id.hashCode()

    val intent = Intent(context, ReminderReceiver::class.java).apply {
        putExtra("extra_title", "$topicTitle · $subName")
        putExtra("extra_body", note.text)
        putExtra("extra_notif_id", reqCode)
    }

    val pendingIntent = PendingIntent.getBroadcast(
        context,
        reqCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val safeTime = if (triggerAt <= System.currentTimeMillis()) {
        System.currentTimeMillis() + 2000L
    } else {
        triggerAt
    }

    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTime, pendingIntent)
                true
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTime, pendingIntent)
                false
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTime, pendingIntent)
            true
        }
    } catch (_: SecurityException) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTime, pendingIntent)
        false
    }
}

fun cancelNoteReminder(context: Context, noteId: String) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = Intent(context, ReminderReceiver::class.java)
    val pendingIntent = PendingIntent.getBroadcast(
        context,
        noteId.hashCode(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    alarmManager.cancel(pendingIntent)
}

fun openSystemAlarm(context: Context, timeMillis: Long?, message: String) {
    val cal = Calendar.getInstance().apply {
        if (timeMillis != null && timeMillis > 0L) timeInMillis = timeMillis
        else add(Calendar.HOUR_OF_DAY, 1)
    }
    val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
        putExtra(AlarmClock.EXTRA_HOUR, cal.get(Calendar.HOUR_OF_DAY))
        putExtra(AlarmClock.EXTRA_MINUTES, cal.get(Calendar.MINUTE))
        putExtra(AlarmClock.EXTRA_MESSAGE, message.take(80))
        putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Не удалось открыть приложение будильника", Toast.LENGTH_SHORT).show()
    }
}

class MainActivity : FragmentActivity() {
    private val requestNotifPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ensureNotificationChannel(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val storageFile = File(filesDir, "notes_topics_v1.json")

        setContent {
            val context = LocalContext.current
            val activity = context as? FragmentActivity
            var appPrefs by remember { mutableStateOf(AppSettingsStorage.load(context)) }
            var lockConfig by remember { mutableStateOf(AppLockManager.getConfig(context)) }
            var isLocked by remember { mutableStateOf(lockConfig.isPinEnabled) }
            val biometricAvailable = remember { AppLockManager.canUseBiometric(context) }

            val systemDark = isSystemInDarkTheme()
            val colorScheme = remember(appPrefs, systemDark) {
                buildAppColorScheme(appPrefs, systemDark)
            }
            val appTypography = remember(appPrefs) {
                buildAppTypography(appPrefs)
            }
            val baseDensity = LocalDensity.current
            val scaledDensity = remember(baseDensity, appPrefs.fontScale) {
                Density(
                    density = baseDensity.density,
                    fontScale = baseDensity.fontScale * appPrefs.fontScale.scale
                )
            }

            CompositionLocalProvider(LocalDensity provides scaledDensity) {
                MaterialTheme(
                    colorScheme = colorScheme, 
                    typography = appTypography) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            TopicNotesScreen(
                                storageFile = storageFile,
                                appPrefs = appPrefs,
                                onUpdatePrefs = { updated ->
                                    appPrefs = updated
                                    AppSettingsStorage.save(context, updated)
                                },
                                lockConfig = lockConfig,
                                onLockConfigChanged = {
                                    lockConfig = AppLockManager.getConfig(context)
                                    if (!lockConfig.isPinEnabled) {
                                        isLocked = false
                                    }
                                },
                                onAppBackgrounded = {
                                    if (lockConfig.isPinEnabled && lockConfig.lockOnBackground) {
                                        isLocked = true
                                    }
                                }
                            )

                            if (isLocked && lockConfig.isPinEnabled) {
                                val triggerBiometric: () -> Unit = {
                                    if (activity != null && lockConfig.isBiometricEnabled && biometricAvailable) {
                                        AppLockManager.showBiometricPrompt(
                                            activity = activity,
                                            onSuccess = { isLocked = false },
                                            onError = { errMsg ->
                                                Toast.makeText(context, errMsg, Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                }

                                LaunchedEffect(isLocked, lockConfig.isBiometricEnabled) {
                                    if (isLocked && lockConfig.isBiometricEnabled && biometricAvailable) {
                                        triggerBiometric()
                                    }
                                }

                                LockScreenOverlay(
                                    allowBiometric = lockConfig.isBiometricEnabled && biometricAvailable,
                                    onUnlocked = { isLocked = false },
                                    onRequestBiometric = triggerBiometric
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteTextWithKoloboks(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    val tokens = remember(text) {
        text.split(Regex("\\s+")).filter { it.isNotEmpty() }
    }
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.Center
    ) {
        tokens.forEach { token ->
            val kolobok = QipSmilesCatalog.findByCode(token)
            if (kolobok != null) {
                QipKolobokIcon(mood = kolobok.mood, size = 24.dp, animated = true)
            } else {
                Text(text = token, style = style, color = color)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicNotesScreen(
    storageFile: File,
    appPrefs: AppPreferences,
    onUpdatePrefs: (AppPreferences) -> Unit,
    lockConfig: LockConfig,
    onLockConfigChanged: () -> Unit,
    onAppBackgrounded: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var topics by remember { mutableStateOf(loadTopics(storageFile)) }

    var selectedTopicId by remember { mutableStateOf(topics.firstOrNull()?.id ?: "") }
    val currentTopic = topics.find { it.id == selectedTopicId } ?: topics.firstOrNull()

    var selectedSubId by remember(currentTopic?.id) {
        mutableStateOf(currentTopic?.subcategories?.firstOrNull()?.id ?: "")
    }
    val currentSub = currentTopic?.subcategories?.find { it.id == selectedSubId }
        ?: currentTopic?.subcategories?.firstOrNull()

    var noteText by remember { mutableStateOf("") }
    var draftReminder by remember { mutableStateOf<Long?>(null) }
    var draftNoteImage by remember { mutableStateOf<String?>(null) }
    var showQipPanel by remember { mutableStateOf(false) }
    var smilesRefreshTrigger by remember { mutableIntStateOf(0) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    fun persist(updated: List<Topic>) {
        topics = updated
        saveTopics(storageFile, updated)
    }

    var showExactAlarmPrompt by remember { mutableStateOf(false) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = BackupManager.exportBackupToUri(context, storageFile, uri)
                res.onSuccess { msg -> BackupManager.showToast(context, msg) }
                    .onFailure { err -> BackupManager.showToast(context, "Ошибка: ${err.message}") }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = BackupManager.importBackupFromUri(context, storageFile, uri)
                res.onSuccess { msg ->
                    val loaded = loadTopics(storageFile)
                    topics = loaded
                    selectedTopicId = loaded.firstOrNull()?.id ?: ""
                    selectedSubId = loaded.firstOrNull()?.subcategories?.firstOrNull()?.id ?: ""
                    BackupManager.showToast(context, msg)
                }.onFailure { err ->
                    BackupManager.showToast(context, "Ошибка: ${err.message}")
                }
            }
        }
    }

    // Функция превращения текущего текста/фото в готовую заметку
    val commitDraftAsNote: (Boolean) -> Unit = { showToast ->
        val clean = noteText.trim()
        if ((clean.isNotEmpty() || draftNoteImage != null) && currentTopic != null && currentSub != null) {
            val newNote = NoteItem(
                id = UUID.randomUUID().toString(),
                text = clean.ifEmpty { "Фото-заметка" },
                createdAt = System.currentTimeMillis(),
                reminderAt = draftReminder,
                imageFileName = draftNoteImage
            )
            val updated = topics.map { t ->
                if (t.id != currentTopic.id) t
                else t.copy(
                    subcategories = t.subcategories.map { s ->
                        if (s.id != currentSub.id) s
                        else s.copy(notes = listOf(newNote) + s.notes)
                    }
                )
            }
            persist(updated)
            if (newNote.reminderAt != null) {
                val exactOk = scheduleNoteReminder(
                    context,
                    newNote,
                    currentTopic.title,
                    currentSub.name
                )
                if (!exactOk) {
                    showExactAlarmPrompt = true
                }
            }
            DraftStorage.clearDraft(context, currentSub.id)
            noteText = ""
            draftReminder = null
            draftNoteImage = null
            showQipPanel = false
            if (showToast) {
                Toast.makeText(context, "Заметка автоматически сохранена", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // При сворачивании приложения: автосохраняем черновик как заметку и включаем блокировку при необходимости
    val latestCommit by rememberUpdatedState(commitDraftAsNote)
    val latestOnBackgrounded by rememberUpdatedState(onAppBackgrounded)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                latestCommit(false)
                latestOnBackgrounded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(currentSub?.id) {
        val subId = currentSub?.id ?: ""
        val (savedText, savedImg, savedRem) = DraftStorage.loadDraft(context, subId)
        noteText = savedText
        draftNoteImage = savedImg
        draftReminder = savedRem
    }

    LaunchedEffect(noteText, draftNoteImage, draftReminder, currentSub?.id) {
        val subId = currentSub?.id ?: return@LaunchedEffect
        if (noteText.isEmpty() && draftNoteImage == null && draftReminder == null) {
            DraftStorage.clearDraft(context, subId)
        } else {
            DraftStorage.saveDraft(context, subId, noteText, draftNoteImage, draftReminder)
        }
    }

    val orderedSmiles = remember(smilesRefreshTrigger) {
        QipSmilesCatalog.getOrderedSmiles(context)
    }

    var showAddTopicDialog by remember { mutableStateOf(false) }
    var editingTopic by remember { mutableStateOf<Topic?>(null) }
    var topicToDelete by remember { mutableStateOf<Topic?>(null) }

    var showAddSubDialog by remember { mutableStateOf(false) }
    var editingSub by remember { mutableStateOf<Subcategory?>(null) }
    var subToDelete by remember { mutableStateOf<Subcategory?>(null) }

    var editingNote by remember { mutableStateOf<NoteItem?>(null) }
    var noteToDelete by remember { mutableStateOf<NoteItem?>(null) }
    var fullscreenImageName by remember { mutableStateOf<String?>(null) }

    var pickDateForNote by remember { mutableStateOf(false) }
    var pendingTimeDialogMillis by remember { mutableStateOf<Long?>(null) }

    val draftPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val saved = LocalMediaStorage.copyAndCompressImage(context, uri, 1280)
            if (saved != null) {
                LocalMediaStorage.deleteMediaFile(context, draftNoteImage)
                draftNoteImage = saved
            }
        }
    }

    fun updateNoteInState(noteId: String, transform: (NoteItem) -> NoteItem) {
        if (currentTopic == null || currentSub == null) return
        val updated = topics.map { t ->
            if (t.id != currentTopic.id) t
            else t.copy(
                subcategories = t.subcategories.map { s ->
                    if (s.id != currentSub.id) s
                    else s.copy(
                        notes = s.notes.map { n ->
                            if (n.id == noteId) transform(n) else n
                        }
                    )
                }
            )
        }
        persist(updated)
    }

    val sortedNotes = remember(currentSub?.notes) {
        (currentSub?.notes ?: emptyList()).sortedWith(
            compareByDescending<NoteItem> { it.isPinned }
                .thenBy { it.isDone }
                .thenByDescending { it.createdAt }
        )
    }

    val cardBorder = if (appPrefs.visuallyImpairedMode) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
    } else null

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Мои заметки", fontWeight = FontWeight.Bold, fontSize = 19.sp)
                            if (lockConfig.isPinEnabled) {
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    Icons.Default.Lock,
                                    contentDescription = "Защита включена",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (noteText.isNotEmpty() || draftNoteImage != null) {
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        "автосохранение",
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        if (currentTopic != null) {
                            IconButton(onClick = { editingTopic = currentTopic }) {
                                Icon(Icons.Default.Edit, contentDescription = "Изменить тему", modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { topicToDelete = currentTopic }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Удалить тему", modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        PrismGlassIconButton(
                            icon = Icons.Default.CreateNewFolder,
                            contentDescription = "Новая тема",
                            onClick = { showAddTopicDialog = true },
                            size = 36.dp
                        )
                        Spacer(Modifier.width(6.dp))
                        PrismGlassIconButton(
                            icon = Icons.Default.Settings,
                            contentDescription = "Настройки",
                            onClick = { showSettingsDialog = true },
                            size = 36.dp,
                            isActive = true
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                        }
                    }
                )

                when (appPrefs.layoutMode) {
                    CategoryLayoutMode.CAROUSEL -> {
                        CarouselCategoriesHeader(
                            topics = topics,
                            currentTopic = currentTopic,
                            currentSub = currentSub,
                            onSelectTopic = { t ->
                                selectedTopicId = t.id
                                selectedSubId = t.subcategories.firstOrNull()?.id ?: ""
                            },
                            onSelectSub = { s -> selectedSubId = s.id },
                            onAddSub = { showAddSubDialog = true },
                            onEditSub = { s -> editingSub = s },
                            onDeleteSub = { s -> subToDelete = s }
                        )
                    }
                    CategoryLayoutMode.TILES -> {
                        TilesCategoriesHeader(
                            topics = topics,
                            currentTopic = currentTopic,
                            currentSub = currentSub,
                            onSelectTopic = { t ->
                                selectedTopicId = t.id
                                selectedSubId = t.subcategories.firstOrNull()?.id ?: ""
                            },
                            onSelectSub = { s -> selectedSubId = s.id },
                            onAddSub = { showAddSubDialog = true },
                            onEditSub = { s -> editingSub = s },
                            onDeleteSub = { s -> subToDelete = s }
                        )
                    }
                    CategoryLayoutMode.CLASSIC, CategoryLayoutMode.FLOWCHART -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            topics.forEach { topic ->
                                val isSelected = topic.id == currentTopic?.id
                                val topicBmp = remember(topic.imageFileName) {
                                    LocalMediaStorage.loadImageBitmap(context, topic.imageFileName)
                                }
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedTopicId = topic.id
                                        selectedSubId = topic.subcategories.firstOrNull()?.id ?: ""
                                    },
                                    label = { Text(topic.title, fontSize = 13.sp) },
                                    leadingIcon = {
                                        if (topicBmp != null) {
                                            Image(
                                                bitmap = topicBmp,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = topic.iconType.toImageVector(),
                                                contentDescription = null,
                                                tint = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else topic.iconType.accent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                )
                            }
                        }

                        if (currentTopic != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                currentTopic.subcategories.forEach { sub ->
                                    val subBmp = remember(sub.imageFileName) {
                                        LocalMediaStorage.loadImageBitmap(context, sub.imageFileName)
                                    }
                                    FilterChip(
                                        selected = sub.id == currentSub?.id,
                                        onClick = { selectedSubId = sub.id },
                                        label = { Text("${sub.name} · ${sub.notes.size}", fontSize = 12.sp) },
                                        leadingIcon = if (subBmp != null) {
                                            {
                                                Image(
                                                    bitmap = subBmp,
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                )
                                            }
                                        } else null
                                    )
                                }
                                IconButton(
                                    onClick = { showAddSubDialog = true },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.AddCircleOutline, contentDescription = "Добавить подкатегорию", modifier = Modifier.size(20.dp))
                                }
                                if (currentSub != null) {
                                    IconButton(
                                        onClick = { editingSub = currentSub },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Переименовать подкатегорию", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { subToDelete = currentSub },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Удалить подкатегорию", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = if (appPrefs.visuallyImpairedMode) 2.dp else 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = {
            if (currentTopic != null && currentSub != null) {
                Surface(
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (showQipPanel) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        MaterialTheme.colorScheme.surfaceContainerHighest,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    "Частые колобки QIP (первые 10) и весь набор:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    orderedSmiles.forEach { smile ->
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    val prefix = if (noteText.isNotEmpty() && !noteText.endsWith(" ")) " " else ""
                                                    noteText += "$prefix${smile.code} "
                                                    QipSmilesCatalog.recordUsage(context, smile.code)
                                                    smilesRefreshTrigger++
                                                }
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                        ) {
                                            QipKolobokIcon(mood = smile.mood, size = 30.dp, animated = true)
                                            Text(
                                                text = smile.title,
                                                fontSize = 9.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (draftNoteImage != null || draftReminder != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (draftNoteImage != null) {
                                    val draftBmp = remember(draftNoteImage) {
                                        LocalMediaStorage.loadImageBitmap(context, draftNoteImage)
                                    }
                                    if (draftBmp != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .background(
                                                    MaterialTheme.colorScheme.secondaryContainer,
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .padding(4.dp)
                                        ) {
                                            Image(
                                                bitmap = draftBmp,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                            )
                                            IconButton(
                                                onClick = {
                                                    LocalMediaStorage.deleteMediaFile(context, draftNoteImage)
                                                    draftNoteImage = null
                                                },
                                                modifier = Modifier.size(26.dp)
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = "Убрать фото", modifier = Modifier.size(15.dp))
                                            }
                                        }
                                    }
                                }

                                if (draftReminder != null) {
                                    InputChip(
                                        selected = true,
                                        onClick = { pickDateForNote = true },
                                        label = { Text("🔔 ${formatTimestamp(draftReminder!!)}", fontSize = 12.sp) },
                                        trailingIcon = {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "Убрать",
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable { draftReminder = null }
                                            )
                                        }
                                    )
                                    AssistChip(
                                        onClick = {
                                            openSystemAlarm(
                                                context,
                                                draftReminder,
                                                noteText.ifBlank { "${currentTopic.title}: ${currentSub.name}" }
                                            )
                                        },
                                        label = { Text("Будильник", fontSize = 12.sp) }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = { showQipPanel = !showQipPanel },
                                modifier = Modifier.size(40.dp)
                            ) {
                                QipKolobokIcon(mood = KolobokMood.SMILE, size = 26.dp, animated = false)
                            }

                            OutlinedTextField(
                                value = noteText,
                                onValueChange = { noteText = it },
                                modifier = Modifier.weight(1f),
                                placeholder = {
                                    Text(
                                        "Заметка в «${currentSub.name}»...",
                                        fontSize = 14.sp
                                    )
                                },
                                shape = RoundedCornerShape(20.dp),
                                maxLines = 4
                            )

                            IconButton(
                                onClick = { draftPhotoPicker.launch("image/*") },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    Icons.Default.AttachFile,
                                    contentDescription = "Прикрепить фото",
                                    tint = if (draftNoteImage != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(
                                onClick = { pickDateForNote = true },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    Icons.Default.NotificationsNone,
                                    contentDescription = "Напомнить",
                                    tint = if (draftReminder != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            PrismGlassIconButton(
                                icon = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Добавить в список",
                                onClick = { commitDraftAsNote(false) },
                                size = 42.dp,
                                isActive = true
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        if (currentTopic != null && currentSub != null) {
            if (sortedNotes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "В разделе «${currentSub.name}» пока пусто.\nНапишите заметку внизу экрана — при сворачивании приложения она сохранится автоматически.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            } else if (appPrefs.layoutMode == CategoryLayoutMode.TILES) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 10.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(sortedNotes, key = { it.id }) { note ->
                        val noteBmp = remember(note.imageFileName) {
                            LocalMediaStorage.loadImageBitmap(context, note.imageFileName)
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            border = cardBorder,
                            colors = CardDefaults.cardColors(
                                containerColor = if (note.isDone)
                                    MaterialTheme.colorScheme.surfaceContainerLowest
                                else
                                    MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Checkbox(
                                        checked = note.isDone,
                                        onCheckedChange = { checked ->
                                            updateNoteInState(note.id) { it.copy(isDone = checked) }
                                        },
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Row {
                                        IconButton(
                                            onClick = { editingNote = note },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "Редактировать", modifier = Modifier.size(15.dp))
                                        }
                                        IconButton(
                                            onClick = { noteToDelete = note },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Удалить", modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }
                                NoteTextWithKoloboks(
                                    text = note.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = if (note.isDone) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (noteBmp != null && note.imageFileName != null) {
                                    Image(
                                        bitmap = noteBmp,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(90.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { fullscreenImageName = note.imageFileName }
                                    )
                                }
                                Text(
                                    text = formatTimestamp(note.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 12.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (appPrefs.layoutMode == CategoryLayoutMode.FLOWCHART) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = cardBorder,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(currentTopic.iconType.toImageVector(), contentDescription = null)
                                    Text(
                                        text = "${currentTopic.title}  ➔  ${currentSub.name} (${sortedNotes.size})",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    items(sortedNotes, key = { it.id }) { note ->
                        val noteBmp = remember(note.imageFileName) {
                            LocalMediaStorage.loadImageBitmap(context, note.imageFileName)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (appPrefs.layoutMode == CategoryLayoutMode.FLOWCHART) {
                                FlowchartNodeConnector(accent = currentTopic.iconType.accent)
                            }
                            Card(
                                modifier = Modifier.weight(1f),
                                border = cardBorder,
                                colors = CardDefaults.cardColors(
                                    containerColor = if (note.isDone)
                                        MaterialTheme.colorScheme.surfaceContainerLowest
                                    else
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        modifier = Modifier
                                            .width(if (appPrefs.visuallyImpairedMode) 6.dp else 4.dp)
                                            .heightIn(min = 68.dp)
                                            .background(currentTopic.iconType.accent)
                                    )
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Checkbox(
                                                checked = note.isDone,
                                                onCheckedChange = { checked ->
                                                    updateNoteInState(note.id) { it.copy(isDone = checked) }
                                                },
                                                modifier = Modifier.size(24.dp)
                                            )
                                            NoteTextWithKoloboks(
                                                text = note.text,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    textDecoration = if (note.isDone) TextDecoration.LineThrough else TextDecoration.None
                                                ),
                                                color = if (note.isDone)
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                else
                                                    MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }

                                        if (noteBmp != null && note.imageFileName != null) {
                                            Image(
                                                bitmap = noteBmp,
                                                contentDescription = "Фото заметки",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(140.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { fullscreenImageName = note.imageFileName }
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = formatTimestamp(note.createdAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                if (note.reminderAt != null) {
                                                    Text(
                                                        text = "🔔 ${formatTimestamp(note.reminderAt)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }

                                            Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                                                IconButton(
                                                    onClick = {
                                                        updateNoteInState(note.id) { it.copy(isPinned = !it.isPinned) }
                                                    },
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (note.isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                                                        contentDescription = "Закрепить",
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                        cm.setPrimaryClip(ClipData.newPlainText("Заметка", note.text))
                                                        Toast.makeText(context, "Скопировано", Toast.LENGTH_SHORT).show()
                                                    },
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.ContentCopy,
                                                        contentDescription = "Копировать",
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { editingNote = note },
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Edit,
                                                        contentDescription = "Редактировать",
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { noteToDelete = note },
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.DeleteOutline,
                                                        contentDescription = "Удалить",
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Создайте тему и подкатегорию для заметок")
            }
        }
    }

    if (showSettingsDialog) {
        SettingsDialog(
            currentPrefs = appPrefs,
            onDismiss = { showSettingsDialog = false },
            onSave = { updated ->
                onUpdatePrefs(updated)
                showSettingsDialog = false
            },
            onExportBackup = {
                showSettingsDialog = false
                exportBackupLauncher.launch(BackupManager.defaultBackupFileName())
            },
            onImportBackup = {
                showSettingsDialog = false
                importBackupLauncher.launch("application/zip")
            },
            onLockConfigChanged = onLockConfigChanged
        )
    }

    if (fullscreenImageName != null) {
        val fullBmp = remember(fullscreenImageName) {
            LocalMediaStorage.loadImageBitmap(context, fullscreenImageName)
        }
        AlertDialog(
            onDismissRequest = { fullscreenImageName = null },
            confirmButton = {
                TextButton(onClick = { fullscreenImageName = null }) { Text("Закрыть") }
            },
            text = {
                if (fullBmp != null) {
                    Image(
                        bitmap = fullBmp,
                        contentDescription = "Просмотр фото",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                    )
                }
            }
        )
    }

    if (showExactAlarmPrompt) {
        AlertDialog(
            onDismissRequest = { showExactAlarmPrompt = false },
            title = { Text("Разрешение на точные напоминания") },
            text = {
                Text(
                    "Чтобы уведомления приходили точно по времени, разрешите «Будильники и напоминания» и «Уведомления» в настройках приложения."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showExactAlarmPrompt = false
                    openExactAlarmSettings(context)
                }) { Text("Настройки будильников") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showExactAlarmPrompt = false
                    openAppSettings(context)
                }) { Text("Все настройки") }
            }
        )
    }

    if (showAddTopicDialog) {
        TopicFormDialog(
            dialogTitle = "Новая тема",
            initialTitle = "",
            initialIcon = TopicIconType.LIST,
            initialImageName = null,
            placeholder = "Например: Машина, Гараж, Дом или Участок",
            confirmLabel = "Создать",
            onDismiss = { showAddTopicDialog = false },
            onConfirm = { title, icon, imgName ->
                val newSub = Subcategory(id = UUID.randomUUID().toString(), name = "Общее")
                val newTopic = Topic(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    iconType = icon,
                    imageFileName = imgName,
                    subcategories = listOf(newSub)
                )
                persist(topics + newTopic)
                selectedTopicId = newTopic.id
                selectedSubId = newSub.id
                showAddTopicDialog = false
            }
        )
    }

    if (editingTopic != null) {
        val target = editingTopic!!
        TopicFormDialog(
            dialogTitle = "Изменить тему",
            initialTitle = target.title,
            initialIcon = target.iconType,
            initialImageName = target.imageFileName,
            placeholder = "Название темы",
            confirmLabel = "Сохранить",
            onDismiss = { editingTopic = null },
            onConfirm = { title, icon, imgName ->
                if (target.imageFileName != null && target.imageFileName != imgName) {
                    LocalMediaStorage.deleteMediaFile(context, target.imageFileName)
                }
                persist(topics.map {
                    if (it.id == target.id) it.copy(title = title, iconType = icon, imageFileName = imgName) else it
                })
                editingTopic = null
            }
        )
    }

    if (topicToDelete != null) {
        val target = topicToDelete!!
        AlertDialog(
            onDismissRequest = { topicToDelete = null },
            title = { Text("Удалить тему?") },
            text = { Text("Тема «${target.title}» и все её подкатегории и заметки будут удалены.") },
            confirmButton = {
                TextButton(onClick = {
                    LocalMediaStorage.deleteMediaFile(context, target.imageFileName)
                    target.subcategories.forEach { s ->
                        LocalMediaStorage.deleteMediaFile(context, s.imageFileName)
                        s.notes.forEach { n -> LocalMediaStorage.deleteMediaFile(context, n.imageFileName) }
                    }
                    val remaining = topics.filterNot { it.id == target.id }
                    persist(remaining)
                    if (selectedTopicId == target.id) {
                        selectedTopicId = remaining.firstOrNull()?.id ?: ""
                    }
                    topicToDelete = null
                }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { topicToDelete = null }) { Text("Отмена") }
            }
        )
    }

    if (showAddSubDialog && currentTopic != null) {
        SubcategoryFormDialog(
            dialogTitle = "Новая подкатегория",
            initialName = "",
            initialImageName = null,
            placeholder = "Например: ТО, Регламент, Закупки или Дела",
            confirmLabel = "Добавить",
            onDismiss = { showAddSubDialog = false },
            onConfirm = { name, imgName ->
                val newSub = Subcategory(
                    id = UUID.randomUUID().toString(),
                    name = name,
                    imageFileName = imgName
                )
                persist(topics.map { t ->
                    if (t.id != currentTopic.id) t
                    else t.copy(subcategories = t.subcategories + newSub)
                })
                selectedSubId = newSub.id
                showAddSubDialog = false
            }
        )
    }

    if (editingSub != null && currentTopic != null) {
        val target = editingSub!!
        SubcategoryFormDialog(
            dialogTitle = "Изменить подкатегорию",
            initialName = target.name,
            initialImageName = target.imageFileName,
            placeholder = "Название подкатегории",
            confirmLabel = "Сохранить",
            onDismiss = { editingSub = null },
            onConfirm = { name, imgName ->
                if (target.imageFileName != null && target.imageFileName != imgName) {
                    LocalMediaStorage.deleteMediaFile(context, target.imageFileName)
                }
                persist(topics.map { t ->
                    if (t.id != currentTopic.id) t
                    else t.copy(
                        subcategories = t.subcategories.map { s ->
                            if (s.id == target.id) s.copy(name = name, imageFileName = imgName) else s
                        }
                    )
                })
                editingSub = null
            }
        )
    }

    if (subToDelete != null && currentTopic != null) {
        val target = subToDelete!!
        AlertDialog(
            onDismissRequest = { subToDelete = null },
            title = { Text("Удалить подкатегорию?") },
            text = { Text("Подкатегория «${target.name}» и её заметки будут удалены.") },
            confirmButton = {
                TextButton(onClick = {
                    LocalMediaStorage.deleteMediaFile(context, target.imageFileName)
                    target.notes.forEach { n -> LocalMediaStorage.deleteMediaFile(context, n.imageFileName) }
                    val updated = topics.map { t ->
                        if (t.id != currentTopic.id) t
                        else t.copy(subcategories = t.subcategories.filterNot { it.id == target.id })
                    }
                    persist(updated)
                    if (selectedSubId == target.id) {
                        selectedSubId = updated.find { it.id == currentTopic.id }?.subcategories?.firstOrNull()?.id ?: ""
                    }
                    subToDelete = null
                }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { subToDelete = null }) { Text("Отмена") }
            }
        )
    }

    if (editingNote != null && currentTopic != null && currentSub != null) {
        val target = editingNote!!
        var editText by remember(target.id) { mutableStateOf(target.text) }
        var editReminder by remember(target.id) { mutableStateOf(target.reminderAt) }
        var editImageName by remember(target.id) { mutableStateOf(target.imageFileName) }

        val editPhotoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent()
        ) { uri ->
            if (uri != null) {
                val saved = LocalMediaStorage.copyAndCompressImage(context, uri, 1280)
                if (saved != null) {
                    editImageName = saved
                }
            }
        }

        AlertDialog(
            onDismissRequest = { editingNote = null },
            title = { Text("Редактировать заметку") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editText,
                        onValueChange = { editText = it },
                        label = { Text("Текст заметки") },
                        minLines = 2,
                        maxLines = 5
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AssistChip(
                            onClick = { editPhotoPicker.launch("image/*") },
                            label = { Text(if (editImageName != null) "Заменить фото" else "Добавить фото") }
                        )
                        if (editImageName != null) {
                            TextButton(onClick = { editImageName = null }) { Text("Удалить фото") }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AssistChip(
                            onClick = {
                                val nextHour = System.currentTimeMillis() + 3600_000L
                                editReminder = if (editReminder == null) nextHour else null
                            },
                            label = {
                                Text(
                                    if (editReminder != null) "🔔 ${formatTimestamp(editReminder!!)}"
                                    else "+1 час напоминание"
                                )
                            }
                        )
                        if (editReminder != null) {
                            TextButton(onClick = { editReminder = null }) { Text("Сбросить") }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = editText.trim()
                    if (clean.isNotEmpty() || editImageName != null) {
                        if (target.imageFileName != null && target.imageFileName != editImageName) {
                            LocalMediaStorage.deleteMediaFile(context, target.imageFileName)
                        }
                        val updatedNote = target.copy(
                            text = clean.ifEmpty { "Фото-заметка" },
                            reminderAt = editReminder,
                            imageFileName = editImageName
                        )
                        updateNoteInState(target.id) { updatedNote }
                        if (updatedNote.reminderAt != null) {
                            val exactOk = scheduleNoteReminder(
                                context,
                                updatedNote,
                                currentTopic.title,
                                currentSub.name
                            )
                            if (!exactOk) showExactAlarmPrompt = true
                        } else {
                            cancelNoteReminder(context, target.id)
                        }
                        editingNote = null
                    }
                }) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { editingNote = null }) { Text("Отмена") }
            }
        )
    }

    if (noteToDelete != null) {
        val target = noteToDelete!!
        AlertDialog(
            onDismissRequest = { noteToDelete = null },
            title = { Text("Удалить заметку?") },
            text = { Text(target.text) },
            confirmButton = {
                TextButton(onClick = {
                    cancelNoteReminder(context, target.id)
                    LocalMediaStorage.deleteMediaFile(context, target.imageFileName)
                    if (currentTopic != null && currentSub != null) {
                        val updated = topics.map { t ->
                            if (t.id != currentTopic.id) t
                            else t.copy(
                                subcategories = t.subcategories.map { s ->
                                    if (s.id != currentSub.id) s
                                    else s.copy(notes = s.notes.filterNot { it.id == target.id })
                                }
                            )
                        }
                        persist(updated)
                    }
                    noteToDelete = null
                }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { noteToDelete = null }) { Text("Отмена") }
            }
        )
    }

    if (pickDateForNote) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = draftReminder ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { pickDateForNote = false },
            confirmButton = {
                TextButton(onClick = {
                    val chosenDate = datePickerState.selectedDateMillis ?: System.currentTimeMillis()
                    pickDateForNote = false
                    pendingTimeDialogMillis = chosenDate
                }) { Text("Далее: время") }
            },
            dismissButton = {
                TextButton(onClick = { pickDateForNote = false }) { Text("Отмена") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (pendingTimeDialogMillis != null) {
        val baseDateMillis = pendingTimeDialogMillis!!
        val initCal = Calendar.getInstance().apply {
            if (draftReminder != null) timeInMillis = draftReminder!!
        }
        var selectedHour by remember { mutableIntStateOf(initCal.get(Calendar.HOUR_OF_DAY)) }
        var selectedMinute by remember { mutableIntStateOf(initCal.get(Calendar.MINUTE)) }

        AlertDialog(
            onDismissRequest = { pendingTimeDialogMillis = null },
            title = { Text("Выберите время") },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = String.format(Locale.getDefault(), "%02d:%02d", selectedHour, selectedMinute),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        WheelNumberPicker(
                            minVal = 0,
                            maxVal = 23,
                            value = selectedHour,
                            onValueChange = { selectedHour = it }
                        )
                        Text(
                            ":",
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        WheelNumberPicker(
                            minVal = 0,
                            maxVal = 59,
                            value = selectedMinute,
                            onValueChange = { selectedMinute = it }
                        )
                    }
                    Text(
                        "Прокручивайте цифры вверх или вниз (минуты 00–59)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val dateCal = Calendar.getInstance().apply { timeInMillis = baseDateMillis }
                    val resultCal = Calendar.getInstance().apply {
                        set(Calendar.YEAR, dateCal.get(Calendar.YEAR))
                        set(Calendar.MONTH, dateCal.get(Calendar.MONTH))
                        set(Calendar.DAY_OF_MONTH, dateCal.get(Calendar.DAY_OF_MONTH))
                        set(Calendar.HOUR_OF_DAY, selectedHour)
                        set(Calendar.MINUTE, selectedMinute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    draftReminder = resultCal.timeInMillis
                    pendingTimeDialogMillis = null
                }) { Text("Ок") }
            },
            dismissButton = {
                TextButton(onClick = { pendingTimeDialogMillis = null }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun WheelNumberPicker(
    minVal: Int,
    maxVal: Int,
    value: Int,
    onValueChange: (Int) -> Unit
) {
    AndroidView(
        factory = { ctx ->
            NumberPicker(ctx).apply {
                minValue = minVal
                maxValue = maxVal
                wrapSelectorWheel = true
                setFormatter { i -> String.format(Locale.getDefault(), "%02d", i) }
                setOnValueChangedListener { _, _, newVal -> onValueChange(newVal) }
            }
        },
        update = { picker ->
            picker.minValue = minVal
            picker.maxValue = maxVal
            if (picker.value != value) {
                picker.value = value
            }
        },
        modifier = Modifier.width(84.dp)
    )
}

@Composable
private fun TopicFormDialog(
    dialogTitle: String,
    initialTitle: String,
    initialIcon: TopicIconType,
    initialImageName: String?,
    placeholder: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String, TopicIconType, String?) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(initialTitle) }
    var chosenIcon by remember { mutableStateOf(initialIcon) }
    var imageName by remember { mutableStateOf(initialImageName) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val saved = LocalMediaStorage.copyAndCompressImage(context, uri, 256)
            if (saved != null) imageName = saved
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    singleLine = true,
                    placeholder = { Text(placeholder) },
                    label = { Text("Название темы") }
                )
                Text("Стандартный значок:", fontWeight = FontWeight.Medium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TopicIconType.entries.forEach { icon ->
                        FilterChip(
                            selected = chosenIcon == icon && imageName == null,
                            onClick = {
                                chosenIcon = icon
                                imageName = null
                            },
                            label = { Text(icon.label) },
                            leadingIcon = {
                                Icon(icon.toImageVector(), contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AssistChip(
                        onClick = { imagePicker.launch("image/*") },
                        label = { Text(if (imageName != null) "Сменить картинку" else "Своя картинка из галереи") },
                        leadingIcon = { Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    if (imageName != null) {
                        TextButton(onClick = { imageName = null }) { Text("Убрать") }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val clean = title.trim()
                if (clean.isNotEmpty()) onConfirm(clean, chosenIcon, imageName)
            }) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
private fun SubcategoryFormDialog(
    dialogTitle: String,
    initialName: String,
    initialImageName: String?,
    placeholder: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String?) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initialName) }
    var imageName by remember { mutableStateOf(initialImageName) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val saved = LocalMediaStorage.copyAndCompressImage(context, uri, 256)
            if (saved != null) imageName = saved
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    placeholder = { Text(placeholder) },
                    label = { Text("Название подкатегории") }
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AssistChip(
                        onClick = { imagePicker.launch("image/*") },
                        label = { Text(if (imageName != null) "Сменить иконку" else "Картинка из галереи") },
                        leadingIcon = { Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    if (imageName != null) {
                        TextButton(onClick = { imageName = null }) { Text("Убрать") }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val clean = name.trim()
                if (clean.isNotEmpty()) onConfirm(clean, imageName)
            }) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

private fun defaultTopics(): List<Topic> = listOf(
    Topic(
        id = "topic_car",
        title = "Машина",
        iconType = TopicIconType.CAR,
        subcategories = listOf(
            Subcategory("sub_car_to", "ТО"),
            Subcategory("sub_car_reg", "Регламент замены"),
            Subcategory("sub_car_wish", "Хотелки")
        )
    ),
    Topic(
        id = "topic_garage",
        title = "Гараж",
        iconType = TopicIconType.GARAGE,
        subcategories = listOf(
            Subcategory("sub_gar_tools", "Инструмент и расходники"),
            Subcategory("sub_gar_tasks", "Дела и доработки")
        )
    ),
    Topic(
        id = "topic_home",
        title = "Дом",
        iconType = TopicIconType.HOME,
        subcategories = listOf(
            Subcategory("sub_home_rep", "Быт и ремонт"),
            Subcategory("sub_home_buy", "Покупки")
        )
    )
)

private fun saveTopics(file: File, topics: List<Topic>) {
    val root = JSONArray()
    topics.forEach { t ->
        val tObj = JSONObject()
        tObj.put("id", t.id)
        tObj.put("title", t.title)
        tObj.put("iconType", t.iconType.name)
        if (t.imageFileName != null) tObj.put("imageFileName", t.imageFileName)

        val subsArr = JSONArray()
        t.subcategories.forEach { s ->
            val sObj = JSONObject()
            sObj.put("id", s.id)
            sObj.put("name", s.name)
            if (s.imageFileName != null) sObj.put("imageFileName", s.imageFileName)

            val notesArr = JSONArray()
            s.notes.forEach { n ->
                val nObj = JSONObject()
                nObj.put("id", n.id)
                nObj.put("text", n.text)
                nObj.put("createdAt", n.createdAt)
                nObj.put("isDone", n.isDone)
                nObj.put("isPinned", n.isPinned)
                if (n.reminderAt != null) nObj.put("reminderAt", n.reminderAt)
                if (n.imageFileName != null) nObj.put("imageFileName", n.imageFileName)
                notesArr.put(nObj)
            }
            sObj.put("notes", notesArr)
            subsArr.put(sObj)
        }
        tObj.put("subcategories", subsArr)
        root.put(tObj)
    }
    file.writeText(root.toString(), Charsets.UTF_8)
}

private fun loadTopics(file: File): List<Topic> {
    if (!file.exists()) return defaultTopics()
    return try {
        val raw = file.readText(Charsets.UTF_8)
        val arr = JSONArray(raw)
        if (arr.length() == 0) return defaultTopics()

        buildList {
            for (i in 0 until arr.length()) {
                val tObj = arr.getJSONObject(i)
                val iconName = tObj.optString("iconType", TopicIconType.LIST.name)
                val iconType = runCatching { TopicIconType.valueOf(iconName) }
                    .getOrDefault(TopicIconType.LIST)
                val tImg = if (tObj.has("imageFileName") && !tObj.isNull("imageFileName"))
                    tObj.optString("imageFileName") else null

                val subsArr = tObj.optJSONArray("subcategories") ?: JSONArray()
                val subs = buildList {
                    for (j in 0 until subsArr.length()) {
                        val sObj = subsArr.getJSONObject(j)
                        val sImg = if (sObj.has("imageFileName") && !sObj.isNull("imageFileName"))
                            sObj.optString("imageFileName") else null
                        val notesArr = sObj.optJSONArray("notes") ?: JSONArray()
                        val notes = buildList {
                            for (k in 0 until notesArr.length()) {
                                val nObj = notesArr.getJSONObject(k)
                                add(
                                    NoteItem(
                                        id = nObj.getString("id"),
                                        text = nObj.getString("text"),
                                        createdAt = nObj.optLong("createdAt", System.currentTimeMillis()),
                                        isDone = nObj.optBoolean("isDone", false),
                                        isPinned = nObj.optBoolean("isPinned", false),
                                        reminderAt = if (nObj.has("reminderAt") && !nObj.isNull("reminderAt"))
                                            nObj.optLong("reminderAt") else null,
                                        imageFileName = if (nObj.has("imageFileName") && !nObj.isNull("imageFileName"))
                                            nObj.optString("imageFileName") else null
                                    )
                                )
                            }
                        }
                        add(
                            Subcategory(
                                id = sObj.getString("id"),
                                name = sObj.getString("name"),
                                imageFileName = sImg,
                                notes = notes
                            )
                        )
                    }
                }
                add(
                    Topic(
                        id = tObj.getString("id"),
                        title = tObj.getString("title"),
                        iconType = iconType,
                        imageFileName = tImg,
                        subcategories = subs
                    )
                )
            }
        }
    } catch (_: Exception) {
        defaultTopics()
    }
}

private fun formatTimestamp(ts: Long): String {
    val sdf = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
    return sdf.format(Date(ts))
}
