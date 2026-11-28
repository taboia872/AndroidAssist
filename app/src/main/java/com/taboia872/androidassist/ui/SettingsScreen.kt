package com.taboia872.androidassist.ui

import com.taboia872.androidassist.backup.BackupStore
import com.taboia872.androidassist.i18n.Strings
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContactPage
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Switch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.taboia872.androidassist.llm.KeyRotation
import com.taboia872.androidassist.llm.LocalServer
import com.taboia872.androidassist.llm.LlmProviders
import com.taboia872.androidassist.llm.ModelCatalog
import com.taboia872.androidassist.memory.MemoryStore
import com.taboia872.androidassist.llm.ModelInfo
import com.taboia872.androidassist.search.SearchEngines
import com.taboia872.androidassist.settings.AppSettings
import com.taboia872.androidassist.tools.ToolAbility
import com.taboia872.androidassist.tts.TtsManager
import com.taboia872.androidassist.tts.FishTts
import com.taboia872.androidassist.tts.FishVoice
import kotlinx.coroutines.launch

enum class SettingsCategory(val labelKey: String) {
    AI(Strings.aiTab),
    VOICE(Strings.voiceTab),
    OUTPUT(Strings.outputTab),
    TOOLS(Strings.toolsTab),
    SYSTEM(Strings.systemTab);

    /**
     * The tab label, read at COMPOSITION time — the old constructor
     * argument froze the label when the class loaded, so switching the app
     * language did not rename the tabs.
     */
    val label: String get() = Strings.t(labelKey)
}

/**
 * One Android ability row: (ability id, icon, title key, description key).
 * The description explains what the tool DOES — the user asked for a
 * short description of every tool.
 */
internal data class AbilityRow(
    val id: String,
    val icon: ImageVector,
    val titleKey: String,
    val descKey: String
)

/**
 * The Android abilities GROUPED BY TYPE (Tools tab). Each group is its
 * own section, so the user sees what belongs together:
 *
 *   Alarme e timer   -> things that wake you up / count down
 *   Agenda           -> calendar events
 *   Apps e conteúdo  -> opening apps, clipboard, sharing
 *   Localização      -> where you are + maps
 *
 * Ids match ToolAbility.
 */
internal val abilityGroups: List<Pair<String, List<AbilityRow>>> = listOf(
    Strings.abilityGroupAlerts to listOf(
        AbilityRow(
            ToolAbility.ALARM, Icons.Default.Alarm,
            Strings.abilityAlarm, Strings.abilityAlarmDesc
        ),
        AbilityRow(
            ToolAbility.TIMER, Icons.Default.Timer,
            Strings.abilityTimer, Strings.abilityTimerDesc
        )
    ),
    Strings.abilityGroupAgenda to listOf(
        AbilityRow(
            ToolAbility.CALENDAR, Icons.Default.Event,
            Strings.abilityCalendar, Strings.abilityCalendarDesc
        )
    ),
    Strings.abilityGroupApps to listOf(
        AbilityRow(
            ToolAbility.OPEN_APP, Icons.Default.Apps,
            Strings.abilityOpenApp, Strings.abilityOpenAppDesc
        ),
        AbilityRow(
            ToolAbility.CLIPBOARD, Icons.Default.ContentCopy,
            Strings.abilityClipboard, Strings.abilityClipboardDesc
        ),
        AbilityRow(
            ToolAbility.SHARE, Icons.Default.Share,
            Strings.abilityShare, Strings.abilityShareDesc
        ),
        AbilityRow(
            ToolAbility.OPEN_URL, Icons.Default.Link,
            Strings.abilityOpenUrl, Strings.abilityOpenUrlDesc
        )
    ),
    Strings.abilityGroupPlace to listOf(
        AbilityRow(
            ToolAbility.LOCATION, Icons.Default.LocationOn,
            Strings.abilityLocation, Strings.abilityLocationDesc
        ),
        AbilityRow(
            ToolAbility.MAP, Icons.Default.Map,
            Strings.abilityMap, Strings.abilityMapDesc
        )
    ),
    Strings.abilityGroupTasks to listOf(
        AbilityRow(
            ToolAbility.SCHEDULE, Icons.Default.Schedule,
            Strings.abilitySchedule, Strings.abilityScheduleDesc
        )
    ),
    Strings.abilityGroupFiles to listOf(
        AbilityRow(
            ToolAbility.FILES, Icons.Default.Folder,
            Strings.abilityFiles, Strings.abilityFilesDesc
        ),
        AbilityRow(
            ToolAbility.MESSAGING, Icons.Default.Message,
            Strings.abilityMessaging, Strings.abilityMessagingDesc
        )
    )
)

/**
 * Settings in the base app's visual language: overview card on top, category
 * tabs, sections as rounded cards with icon list items, choices in large
 * dialogs. Driven entirely by AppSettings — one source of truth.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    /** Opens the scheduled tasks (the MainActivity's screen state). */
    onOpenTasks: (() -> Unit)? = null,
    /** Opens the prompt inspector (the MainActivity's screen state). */
    onOpenPromptInspector: (() -> Unit)? = null,
    /**
     * The selected tab. It is owned by the MainActivity (not by this
     * screen) so it survives the trip to the prompt inspector / the task
     * list and back: the user returns to the tab he came from.
     */
    initialCategory: SettingsCategory = SettingsCategory.AI,
    /** The user picked another tab. */
    onCategorySelected: (SettingsCategory) -> Unit = { },
    /**
     * Scroll to this anchor when the screen appears: the item the user
     * opened the sub-screen from (the prompt inspector, the task list).
     * The MainActivity owns it, so coming BACK lands on the exact place
     * the user left.
     */
    scrollToAnchor: String? = null
) {
    val cfg by AppSettings.config.collectAsState()
    val provider = LlmProviders.byId(cfg.providerId)
    val context = LocalContext.current

    // The tab lives OUTSIDE this screen (the MainActivity owns it), so
    // going to the prompt inspector and coming back lands on the SAME tab
    // instead of resetting to the first one.
    val settingsCategory = initialCategory
    val settingsScrollState = rememberScrollState()
    // The Y position (in the root) of the anchors the user can come back to
    // (the prompt inspector / the task list item) and of the scrolling
    // column. The column itself does NOT move when the content scrolls, so
    // (item - column) is exactly the scroll offset of the item.
    val anchorPositions = remember { mutableStateMapOf<String, Int>() }
    var scrollColumnTop by remember { mutableIntStateOf(0) }
    // The swipe that collapses the Settings back to the chat lives in the
    // gesture handler below; keep a FRESH reference to it so the handler
    // never calls a stale callback.
    val currentOnBack by rememberUpdatedState(onBack)

    var showProviderDialog by remember { mutableStateOf(false) }
    // The LOCAL llama.cpp server: is it up? (null = not the local
    // provider, or not checked yet)
    var localServerUp by remember { mutableStateOf<Boolean?>(null) }
    var showKeyDialog by remember { mutableStateOf(false) }
    var showModelDialog by remember { mutableStateOf(false) }
    var showUrlDialog by remember { mutableStateOf(false) }
    var showPromptDialog by remember { mutableStateOf(false) }
    var showVoiceLangDialog by remember { mutableStateOf(false) }
    var showVoiceMethodDialog by remember { mutableStateOf(false) }
    var showWhisperModelDialog by remember { mutableStateOf(false) }
    var showVoiceGroqKeyDialog by remember { mutableStateOf(false) }
    var showTtsMethodDialog by remember { mutableStateOf(false) }
    var showFishKeyDialog by remember { mutableStateOf(false) }
    var showFishModelDialog by remember { mutableStateOf(false) }
    var showFishVoiceDialog by remember { mutableStateOf(false) }
    var showSearchEngineDialog by remember { mutableStateOf(false) }
    var showSearchKeyDialog by remember { mutableStateOf(false) }
    var showPersonaDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showTtsLangDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showAccentDialog by remember { mutableStateOf(false) }
    var showCalendarDialog by remember { mutableStateOf(false) }
    var showAppWhitelistDialog by remember { mutableStateOf(false) }
    var showMemoriesDialog by remember { mutableStateOf(false) }

    // ---- Backup (fractional): pending kind drives the SAF launcher result ----
    var pendingBackupKind by remember { mutableStateOf<String?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val kind = pendingBackupKind
        if (uri != null && kind != null) {
            try {
                BackupStore.export(context, kind, uri)
            } catch (e: Exception) {
                android.widget.Toast.makeText(context, e.message ?: "?", android.widget.Toast.LENGTH_LONG).show()
            }
        }
        pendingBackupKind = null
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: SecurityException) {
            }
            try {
                val (kind, data) = BackupStore.read(uri, context)
                restoreBackupData(context, kind, data)
            } catch (e: Exception) {
                android.widget.Toast.makeText(context, e.message ?: "?", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }
    // ---- Workspace folder (SAF tree) + contacts permission -------------
    var showWorkspaceFolderDialog by remember { mutableStateOf(false) }
    // The tree picker: the user points at a folder; the grant is persisted
    // so the folder stays reachable after a restart.
    val workspaceFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val ok = com.taboia872.androidassist.tools.Workspace
                .persistPermission(context, uri)
            if (ok) {
                // Release the OLD grant before taking the new one.
                com.taboia872.androidassist.tools.Workspace.releasePermission(context)
                AppSettings.update { it.copy(workspaceFolderUri = uri.toString()) }
            } else {
                android.widget.Toast.makeText(
                    context,
                    Strings.t(Strings.workspaceFolderNone),
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        AppSettings.update { it.copy(contactsPermissionGranted = granted) }
    }

    var showCalendarModeDialog by remember { mutableStateOf(false) }
    var calendarPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }
    var calendarsList by remember { mutableStateOf<List<Pair<Long, String>>>(emptyList()) }
    var showSearchCountDialog by remember { mutableStateOf(false) }
    var showMaxToolCallsDialog by remember { mutableStateOf(false) }
    var showMaxContextTurnsDialog by remember { mutableStateOf(false) }
    var showVoiceSilenceDialog by remember { mutableStateOf(false) }
    var showSearchRegionDialog by remember { mutableStateOf(false) }
    var showSearchFreshnessDialog by remember { mutableStateOf(false) }

    LaunchedEffect(settingsCategory) { settingsScrollState.scrollTo(0) }
    // Coming back from the prompt inspector / the task list: scroll to the
    // item the user opened, so he lands where he left (the section right
    // below "Assistente", not the top of the tab).
    LaunchedEffect(scrollToAnchor) {
        val anchor = scrollToAnchor ?: return@LaunchedEffect
        // The position is only known after the item is laid out.
        repeat(8) {
            val y = anchorPositions[anchor]
            if (y != null) {
                settingsScrollState.scrollTo((y - scrollColumnTop).coerceAtLeast(0))
                return@LaunchedEffect
            }
            kotlinx.coroutines.delay(50)
        }
    }

    val keyStatus = if (provider.requiresKey) {
        val n = AppSettings.keysFor(provider.id).size
        if (n > 0) "${provider.displayName} • $n ${Strings.t(Strings.keysSaved)}"
        else "${provider.displayName} key needed"
    } else Strings.t(Strings.noKeyRequired)

    val modelLabel = cfg.model.ifBlank { "Select model" }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text(Strings.t(Strings.titleSettings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(settingsScrollState)
                    .onGloballyPositioned { scrollColumnTop = it.positionInRoot().y.toInt() }
                    .pointerInput(settingsCategory) {
                        // Horizontal-first detection: only claim the gesture when
                        // it is clearly horizontal, so VERTICAL scrolling of the
                        // settings list and horizontal rows inside (chips, etc.)
                        // are not hijacked.
                        awaitEachGesture {
                                                    var dx = 0f
                            var dy = 0f
                            var horizontal = false
                            var claimed = false
                            do {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: break
                                dx += change.positionChange().x
                                dy += change.positionChange().y
                                if (!claimed) {
                                    if (kotlin.math.abs(dx) > 40.dp.toPx() &&
                                        kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.5f
                                    ) {
                                        horizontal = true
                                        claimed = true
                                    } else if (kotlin.math.abs(dy) > 40.dp.toPx()) {
                                        break
                                    }
                                }
                                if (claimed) change.consume()
                            } while (event.changes.any { it.pressed })
                            if (horizontal) {
                                val idx = SettingsCategory.entries.indexOf(settingsCategory)
                                val threshold = 90.dp.toPx()
                                if (dx < -threshold && idx < SettingsCategory.entries.size - 1) {
                                    onCategorySelected(SettingsCategory.entries[idx + 1])
                                } else if (dx > threshold) {
                                    if (idx > 0) {
                                        onCategorySelected(SettingsCategory.entries[idx - 1])
                                    } else {
                                        // FIRST TAB (Modelo): there is no tab
                                        // before it, so the drag LEFT->RIGHT
                                        // COLLAPSES the settings and goes back
                                        // to the chat — the mirror of the
                                        // right->left drag that opened it.
                                        currentOnBack()
                                    }
                                }
                            }
                        }
                    }
                    .padding(bottom = 20.dp)
            ) {
                SettingsOverviewCard(
                    personaName = AppSettings.activePersonaName(),
                    hasPersonas = AppSettings.personas().isNotEmpty(),
                    onPersonaClick = { showPersonaDialog = true },
                    provider = provider.displayName,
                    model = modelLabel,
                    keyStatus = keyStatus
                )

                SettingsCategoryTabs(
                    selectedCategory = settingsCategory,
                    onCategorySelected = { onCategorySelected(it) }
                )

                if (settingsCategory == SettingsCategory.AI) {
                    // Probe the local server whenever the provider (or
                    // its address) changes: the user starts it with
                    // ./router.sh in Termux.
                    LaunchedEffect(cfg.providerId, cfg.baseUrl) {
                        localServerUp = if (provider.id == LlmProviders.LOCAL.id &&
                            cfg.baseUrl.isNotBlank()
                        ) {
                            LocalServer.isUp(cfg.baseUrl)
                        } else {
                            null
                        }
                    }
                    SettingsSection(title = Strings.t(Strings.apiConfig)) {
                        SettingsItem(
                            icon = Icons.Default.Cloud,
                            title = Strings.t(Strings.cloudProvider),
                            subtitle = when (localServerUp) {
                                true -> provider.displayName + " — " +
                                    Strings.t(Strings.localServerUp)
                                false -> provider.displayName + " — " +
                                    Strings.t(Strings.localServerDown)
                                else -> provider.displayName
                            },
                            onClick = { showProviderDialog = true }
                        )
                        SettingsItem(
                            icon = Icons.Default.Key,
                            title = "${provider.displayName} ${Strings.t(Strings.apiKeyItem)}",
                            subtitle = if (AppSettings.keysFor(provider.id).isNotEmpty())
                                "${AppSettings.keysFor(provider.id).size} ${Strings.t(Strings.keysSaved)}"
                            else if (provider.requiresKey)
                                Strings.t(Strings.requiredSavedEncrypted)
                            else Strings.t(Strings.notRequiredProvider),
                            onClick = { showKeyDialog = true }
                        )
                        SettingsItem(
                            icon = Icons.Default.Link,
                            title = "Base URL",
                            subtitle = cfg.baseUrl.ifBlank { "Not set" },
                            onClick = { showUrlDialog = true }
                        )
                    }

                    SettingsSection(title = Strings.t(Strings.aiModel)) {
                        SettingsItem(
                            icon = Icons.Default.SmartToy,
                            title = Strings.t(Strings.model),
                            subtitle = modelLabel,
                            onClick = { showModelDialog = true }
                        )
                                                SettingsItem(
                            icon = Icons.Default.Edit,
                            title = Strings.t(Strings.systemPrompt),
                            subtitle = cfg.systemPrompt.take(50) +
                                if (cfg.systemPrompt.length > 50) "..." else "",
                            onClick = { showPromptDialog = true }
                        )
                        SettingsItemWithSwitch(
                            icon = Icons.Default.Bolt,
                            title = Strings.t(Strings.noThinkLabel),
                            subtitle = Strings.t(Strings.noThinkSub),
                            checked = cfg.noThink,
                            onCheckedChange = { on ->
                                AppSettings.update { it.copy(noThink = on) }
                            }
                        )
                        SettingsItemWithSwitch(
                            icon = Icons.Default.Compress,
                            title = Strings.t(Strings.slimPromptLabel),
                            subtitle = Strings.t(Strings.slimPromptSub),
                            checked = cfg.slimPrompt,
                            onCheckedChange = { on ->
                                AppSettings.update { it.copy(slimPrompt = on) }
                            }
                        )
                    }

                    SettingsSection(title = Strings.t(Strings.limitsSection)) {
                        SettingsItem(
                            icon = Icons.Default.Build,
                            title = Strings.t(Strings.maxToolCallsLabel),
                            subtitle = Strings.t(Strings.maxToolCallsSub) +
                                " • ${cfg.maxToolCalls}",
                            onClick = { showMaxToolCallsDialog = true }
                        )
                        SettingsItem(
                            icon = Icons.Default.History,
                            title = Strings.t(Strings.maxContextTurnsLabel),
                            subtitle = if (cfg.maxContextTurns <= 0)
                                Strings.t(Strings.allTurns)
                            else "${cfg.maxContextTurns} ${Strings.t(Strings.turns)}",
                            onClick = { showMaxContextTurnsDialog = true }
                        )
                    }


                }

                if (settingsCategory == SettingsCategory.VOICE) {
                    SettingsSection(title = Strings.t(Strings.voiceInputSection)) {
                        SettingsItem(
                            icon = Icons.Default.RecordVoiceOver,
                            title = Strings.t(Strings.speechRecognition),
                            subtitle = if (cfg.voiceMethod == "system")
                                Strings.t(Strings.systemRecognizerShort)
                            else Strings.t(Strings.groqWhisperOnline),
                            onClick = { showVoiceMethodDialog = true }
                        )
                        if (cfg.voiceMethod != "system") {
                            SettingsItem(
                                icon = Icons.Default.SmartToy,
                                title = Strings.t(Strings.whisperModelItem),
                                subtitle = cfg.whisperModel,
                                onClick = { showWhisperModelDialog = true }
                            )
                        }
                        SettingsItemWithSwitch(
                            icon = Icons.Default.Mic,
                            title = Strings.t(Strings.autoStart),
                            subtitle = Strings.t(Strings.autoStartSub),
                            checked = cfg.autoStartVoice,
                            onCheckedChange = {
                                AppSettings.update { c -> c.copy(autoStartVoice = it) }
                            }
                        )
                        SettingsItemWithSwitch(
                            icon = Icons.AutoMirrored.Filled.Send,
                            title = Strings.t(Strings.autoSend),
                            subtitle = Strings.t(Strings.autoSendSub),
                            checked = cfg.autoSendVoice,
                            onCheckedChange = {
                                AppSettings.update { c -> c.copy(autoSendVoice = it) }
                            }
                        )
                        SettingsItem(
                            icon = Icons.Default.Translate,
                            title = Strings.t(Strings.recognitionLanguage),
                            subtitle = cfg.voiceLanguage.ifBlank { Strings.t(Strings.systemDefault) },
                            onClick = { showVoiceLangDialog = true }
                        )
                        SettingsItem(
                            icon = Icons.Default.Schedule,
                            title = Strings.t(Strings.voiceSilenceLabel),
                            subtitle = Strings.t(Strings.voiceSilenceSub) + " • " +
                                (cfg.voiceSilenceMs / 1000.0).toString().replace(".0", "") +
                                " " + Strings.t(Strings.secondsShort),
                            onClick = { showVoiceSilenceDialog = true }
                        )
                        if (cfg.voiceMethod != "system") {
                            SettingsItem(
                                icon = Icons.Default.Key,
                                title = Strings.t(Strings.groqApiKey),
                                subtitle = if (AppSettings.keysFor("groq").isNotEmpty())
                                    "${AppSettings.keysFor("groq").size} ${Strings.t(Strings.keysSaved)}"
                                else Strings.t(Strings.requiredForWhisper),
                                onClick = { showVoiceGroqKeyDialog = true }
                            )
                        }
                    }
                }

                if (settingsCategory == SettingsCategory.OUTPUT) {
                    val testScope = rememberCoroutineScope()
                    SettingsSection(title = Strings.t(Strings.speechOutputSection)) {
                        val ttsState by TtsManager.state.collectAsState()
                        val fishState by FishTts.state.collectAsState()
                        val activeSubtitle = when (cfg.ttsMethod) {
                            "fish" -> when (val fs = fishState) {
                                is TtsManager.TtsState.Failed -> fs.reason
                                is TtsManager.TtsState.Speaking -> Strings.t(Strings.speaking)
                                is TtsManager.TtsState.Initializing -> Strings.t(Strings.fishSynth)
                                else -> "FishAudio online • ${cfg.fishModel}"
                            }
                            else -> when (ttsState) {
                                is TtsManager.TtsState.Failed ->
                                    (ttsState as TtsManager.TtsState.Failed).reason
                                is TtsManager.TtsState.Speaking -> Strings.t(Strings.speaking)
                                is TtsManager.TtsState.Initializing -> Strings.t(Strings.ttsEngineStarting)
                                else -> Strings.t(Strings.systemTtsOffline)
                            }
                        }
                        SettingsItemWithSwitch(
                            icon = Icons.Default.VolumeUp,
                            title = Strings.t(Strings.readAloud),
                            subtitle = activeSubtitle,
                            checked = cfg.ttsEnabled,
                            onCheckedChange = { enabled ->
                                AppSettings.update { c -> c.copy(ttsEnabled = enabled) }
                                if (!enabled) {
                                    TtsManager.stop()
                                    FishTts.stop()
                                }
                            }
                        )
                        SettingsItem(
                            icon = Icons.Default.RecordVoiceOver,
                            title = Strings.t(Strings.speechEngine),
                            subtitle = if (cfg.ttsMethod == "fish")
                                Strings.t(Strings.fishOnlineNatural)
                            else Strings.t(Strings.systemTtsOfflineShort),
                            onClick = { showTtsMethodDialog = true }
                        )
                        if (cfg.ttsMethod != "fish") {
                            SettingsItem(
                                icon = Icons.Default.Translate,
                                title = Strings.t(Strings.synthesisLanguage),
                                subtitle = cfg.ttsLanguage.ifBlank { Strings.t(Strings.systemDefault) },
                                onClick = { showTtsLangDialog = true }
                            )
                        }
                        if (cfg.ttsMethod == "fish") {
                            SettingsItem(
                                icon = Icons.Default.Key,
                                title = Strings.t(Strings.fishApiKey),
                                subtitle = if (AppSettings.keysFor("fish").isNotEmpty())
                                    "${AppSettings.keysFor("fish").size} ${Strings.t(Strings.keysSaved)}"
                                else Strings.t(Strings.requiredFish),
                                onClick = { showFishKeyDialog = true }
                            )
                            SettingsItem(
                                icon = Icons.Default.SmartToy,
                                title = Strings.t(Strings.fishModelItem),
                                subtitle = cfg.fishModel,
                                onClick = { showFishModelDialog = true }
                            )
                            SettingsItem(
                                icon = Icons.Default.Face,
                                title = Strings.t(Strings.voiceTab),
                                subtitle = cfg.fishVoiceName.ifBlank { Strings.t(Strings.platformDefaultVoice) },
                                onClick = { showFishVoiceDialog = true }
                            )
                        }
                        SettingsItem(
                            icon = Icons.Default.PlayArrow,
                            title = Strings.t(Strings.testVoice),
                            subtitle = Strings.t(Strings.testVoiceSub),
                            onClick = {
                                if (cfg.ttsMethod == "fish") {
                                    testScope.launch { FishTts.speak(Strings.t(Strings.testSentence)) }
                                } else if (!TtsManager.speak(
                                        Strings.t(Strings.testSentence),
                                        utteranceId = "test"
                                    )
                                ) {
                                    android.widget.Toast.makeText(
                                        context,
                                        Strings.t(Strings.ttsNotReady),
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        )
                    }
                }

                if (settingsCategory == SettingsCategory.TOOLS) {
                    // ====================================================
                    // TOOLS TAB — grouped by TYPE (user request):
                    //   1. Internet (web search)
                    //   2. Android abilities — one switch + description
                    //      per skill, grouped by category
                    //   3. Memories
                    //   4. Web search parameters
                    // ====================================================

                    // ---- 1. INTERNET -------------------------------------
                    SettingsSection(title = Strings.t(Strings.webSearchSection)) {
                        SettingsItemWithSwitch(
                            icon = Icons.Default.TravelExplore,
                            title = Strings.t(Strings.searchTheWeb),
                            subtitle = Strings.t(Strings.searchTheWebDesc),
                            checked = cfg.webSearchEnabled,
                            onCheckedChange = { enabled ->
                                AppSettings.update { c -> c.copy(webSearchEnabled = enabled) }
                            }
                        )
                        SettingsItem(
                            icon = Icons.Default.Search,
                            title = Strings.t(Strings.searchEngine),
                            subtitle = SearchEngines.byId(cfg.searchEngine).name +
                                if (SearchEngines.isConfigured(cfg.searchEngine)) ""
                                else " • ${Strings.t(Strings.apiKeyNeeded)}",
                            onClick = { showSearchEngineDialog = true }
                        )
                        val engine = SearchEngines.byId(cfg.searchEngine)
                        if (engine.keySlot != null) {
                            SettingsItem(
                                icon = Icons.Default.Key,
                                title = "${engine.name} ${Strings.t(Strings.apiKeyItem)}",
                                subtitle = if (AppSettings.keysFor(engine.keySlot).isNotEmpty())
                                    "${AppSettings.keysFor(engine.keySlot).size} ${Strings.t(Strings.keysSaved)}"
                                else engine.hint,
                                onClick = { showSearchKeyDialog = true }
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Text(
                                "${Strings.t(Strings.privacyColon)} ${engine.privacy}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // ---- 2. ANDROID ABILITIES -----------------------------
                    SettingsSection(title = Strings.t(Strings.deviceToolsLabel)) {
                        SettingsItemWithSwitch(
                            icon = Icons.Default.Build,
                            title = Strings.t(Strings.deviceToolsLabel),
                            subtitle = Strings.t(Strings.deviceToolsChatHint),
                            checked = cfg.deviceToolsEnabled,
                            onCheckedChange = { on ->
                                AppSettings.update { it.copy(deviceToolsEnabled = on) }
                            }
                        )
                        // The abilities are listed to explain WHAT the model
                        // can do. There is NO per-ability switch here on
                        // purpose: the device tools stay enabled and the
                        // user unmarks the ones he does not want IN THE CHAT
                        // (the "+" menu of the chat screen). Two places
                        // controlling the same switch was the conflict the
                        // user reported.
                        if (cfg.deviceToolsEnabled) {
                            abilityGroups.forEach { (groupTitleKey, rows) ->
                                Text(
                                    Strings.t(groupTitleKey),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(
                                        start = 28.dp, end = 28.dp, top = 14.dp, bottom = 2.dp
                                    )
                                )
                                rows.forEach { row ->
                                    SettingsItem(
                                        icon = row.icon,
                                        title = Strings.t(row.titleKey),
                                        subtitle = Strings.t(row.descKey),
                                        onClick = { },
                                        trailingArrow = false
                                    )
                                }
                            }
                        }
                    }

                    // ---- 3. WORKSPACE + CONTACTS ---------------------------
                    SettingsSection(title = Strings.t(Strings.abilityGroupFiles)) {
                        val folderName = com.taboia872.androidassist.tools.Workspace
                            .folderName(context)
                        SettingsItem(
                            icon = Icons.Default.Folder,
                            title = Strings.t(Strings.workspaceFolderLabel),
                            subtitle = if (cfg.workspaceFolderUri.isBlank())
                                Strings.t(Strings.workspaceFolderNone)
                            else if (folderName.isNotBlank())
                                Strings.t(Strings.workspaceFolderSet) + " — " + folderName
                            else Strings.t(Strings.workspaceFolderSet),
                            onClick = { workspaceFolderLauncher.launch(null) }
                        )
                        if (cfg.workspaceFolderUri.isNotBlank()) {
                            SettingsItem(
                                icon = Icons.Default.Delete,
                                title = Strings.t(Strings.workspaceFolderClear),
                                subtitle = "",
                                onClick = {
                                    com.taboia872.androidassist.tools.Workspace
                                        .releasePermission(context)
                                    AppSettings.update { it.copy(workspaceFolderUri = "") }
                                }
                            )
                        }
                        val contactsGranted =
                            context.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) ==
                                android.content.pm.PackageManager.PERMISSION_GRANTED
                        SettingsItem(
                            icon = Icons.Default.ContactPage,
                            title = Strings.t(Strings.contactsPermissionLabel),
                            subtitle = if (contactsGranted)
                                Strings.t(Strings.contactsPermissionGranted)
                            else Strings.t(Strings.contactsPermissionDenied),
                            onClick = {
                                if (contactsGranted) {
                                    // Let the user revoke it from the system.
                                    val intent = Intent(
                                        android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        android.net.Uri.parse("package:${context.packageName}")
                                    )
                                    try {
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                    }
                                } else {
                                    contactsPermissionLauncher.launch(
                                        android.Manifest.permission.READ_CONTACTS
                                    )
                                }
                            }
                        )
                    }

                    // ---- 4. AGENDA (calendar specifics) -------------------
                    SettingsSection(title = Strings.t(Strings.abilityGroupAgenda)) {
                        SettingsItem(
                            icon = Icons.Default.Event,
                            title = Strings.t(Strings.calendarModeLabel),
                            subtitle = if (cfg.calendarMode == "direct")
                                Strings.t(Strings.calendarModeDirect)
                            else Strings.t(Strings.calendarModeConfirm),
                            onClick = { showCalendarModeDialog = true }
                        )
                        if (cfg.calendarMode == "direct") {
                            SettingsItem(
                                icon = Icons.Default.Event,
                                title = Strings.t(Strings.defaultCalendarLabel),
                                subtitle = currentCalendarName(context, cfg.defaultCalendarId, calendarsList),
                                onClick = {
                                    // Need permission to list calendars; ask then refresh
                                    val perms = arrayOf(
                                        android.Manifest.permission.READ_CALENDAR,
                                        android.Manifest.permission.WRITE_CALENDAR
                                    )
                                    val need = perms.filter {
                                        context.checkSelfPermission(it) !=
                                            android.content.pm.PackageManager.PERMISSION_GRANTED
                                    }
                                    if (need.isEmpty()) {
                                        calendarsList = listSystemCalendars(context)
                                        showCalendarDialog = true
                                    } else {
                                        calendarPermissionLauncher.launch(need.toTypedArray())
                                    }
                                }
                            )
                        }
                        SettingsItem(
                            icon = Icons.Default.Apps,
                            title = Strings.t(Strings.allowedAppsLabel),
                            subtitle = cfg.allowedApps.let {
                                try {
                                    val arr = org.json.JSONArray(it)
                                    if (arr.length() == 0) Strings.t(Strings.allowedAppsAll)
                                    else "${arr.length()} " + Strings.t(Strings.allowedAppsCount)
                                } catch (e: Exception) { Strings.t(Strings.allowedAppsAll) }
                            },
                            onClick = { showAppWhitelistDialog = true }
                        )
                    }

                    // ---- 4. MEMORIES --------------------------------------
                    SettingsSection(title = Strings.t(Strings.memoriesLabel)) {
                        SettingsItemWithSwitch(
                            icon = Icons.Default.Psychology,
                            title = Strings.t(Strings.memoryToolsLabel),
                            subtitle = Strings.t(Strings.memoryToolsSub),
                            checked = cfg.memoryToolsEnabled,
                            onCheckedChange = { on ->
                                AppSettings.update { it.copy(memoryToolsEnabled = on) }
                            }
                        )
                        SettingsItemWithSwitch(
                            icon = Icons.Default.Save,
                            title = Strings.t(Strings.memoriesInPromptLabel),
                            subtitle = Strings.t(Strings.memoriesInPromptSub),
                            checked = cfg.memoriesInPrompt,
                            onCheckedChange = { on ->
                                AppSettings.update { it.copy(memoriesInPrompt = on) }
                            }
                        )
                        SettingsItem(
                            icon = Icons.Default.Save,
                            title = Strings.t(Strings.memoriesManageLabel),
                            subtitle = Strings.t(Strings.memoriesHint),
                            onClick = { showMemoriesDialog = true }
                        )
                    }

                    // ---- 5. WEB SEARCH PARAMETERS -------------------------
                    SettingsSection(title = Strings.t(Strings.searchParamsSection)) {
                        SettingsItem(
                            icon = Icons.Default.Tune,
                            title = Strings.t(Strings.resultCount),
                            subtitle = "${cfg.searchResultCount} ${Strings.t(Strings.results)}",
                            onClick = { showSearchCountDialog = true }
                        )
                        SettingsItem(
                            icon = Icons.Default.Public,
                            title = Strings.t(Strings.searchRegionLabel),
                            subtitle = if (cfg.searchRegion.isBlank()) Strings.t(Strings.systemDefault)
                            else regionName(cfg.searchRegion),
                            onClick = { showSearchRegionDialog = true }
                        )
                        SettingsItem(
                            icon = Icons.Default.Schedule,
                            title = Strings.t(Strings.searchFreshnessLabel),
                            subtitle = when (cfg.searchFreshness) {
                                "day" -> Strings.t(Strings.freshDay)
                                "week" -> Strings.t(Strings.freshWeek)
                                "month" -> Strings.t(Strings.freshMonth)
                                else -> Strings.t(Strings.freshAny)
                            },
                            onClick = { showSearchFreshnessDialog = true }
                        )
                    }
                }

                if (settingsCategory == SettingsCategory.SYSTEM) {
                    val roleManager = remember {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                            context.getSystemService(android.app.role.RoleManager::class.java)
                        else null
                    }
                    // Observable (not remember-cached forever): refreshes after
                    // each role request so the UI reflects reality immediately.
                    var isDefaultAssistant by remember {
                        mutableStateOf(
                            roleManager?.isRoleAvailable(android.app.role.RoleManager.ROLE_ASSISTANT) == true &&
                                roleManager.isRoleHeld(android.app.role.RoleManager.ROLE_ASSISTANT)
                        )
                    }

                    fun refreshAssistantRole() {
                        isDefaultAssistant =
                            roleManager?.isRoleAvailable(android.app.role.RoleManager.ROLE_ASSISTANT) == true &&
                                roleManager.isRoleHeld(android.app.role.RoleManager.ROLE_ASSISTANT)
                    }

                    // MIUI/HyperOS often silently swallows the RoleManager
                    // request dialog for third-party assistants. Fallback:
                    // deep-link the system voice-input/assistant settings so
                    // the user can flip it manually.
                    fun openSystemAssistantSettings() {
                        try {
                            context.startActivity(
                                Intent(android.provider.Settings.ACTION_VOICE_INPUT_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } catch (e: Exception) {
                            try {
                                context.startActivity(
                                    Intent(android.provider.Settings.ACTION_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            } catch (e2: Exception) {
                            }
                        }
                    }

                    val intentLauncher = rememberLauncherForActivityResult(
                        ActivityResultContracts.StartActivityForResult()
                    ) {
                        // Re-check: AOSP grants here. On MIUI the dialog never
                        // showed, so the role is still unheld → send the user
                        // to system settings instead.
                        refreshAssistantRole()
                        if (!isDefaultAssistant) {
                            android.widget.Toast.makeText(
                                context,
                                Strings.t(Strings.ifNoDialogAppeared),
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                            openSystemAssistantSettings()
                        }
                    }

                    SettingsSection(title = Strings.t(Strings.themeSection)) {
                        SettingsItem(
                            icon = Icons.Default.Palette,
                            title = Strings.t(Strings.appThemeLabel),
                            subtitle = when (cfg.appTheme) {
                                "dynamic" -> Strings.t(Strings.themeDynamic)
                                "light" -> Strings.t(Strings.themeLight)
                                "dark" -> Strings.t(Strings.themeDark)
                                else -> Strings.t(Strings.themeSystem)
                            },
                            onClick = { showThemeDialog = true }
                        )
                        SettingsItem(
                            icon = Icons.Default.Circle,
                            title = Strings.t(Strings.accentColorLabel),
                            subtitle = accentName(cfg.accentColor),
                            onClick = { showAccentDialog = true }
                        )
                    }

                    SettingsSection(title = Strings.t(Strings.appLanguage)) {
                        SettingsItem(
                            icon = Icons.Default.Language,
                            title = Strings.t(Strings.appLanguage),
                            subtitle = when (cfg.appLanguage) {
                                "pt" -> "Português (Brasil)"
                                "en" -> "English"
                                else -> Strings.t(Strings.systemDefault)
                            },
                            onClick = { showLanguageDialog = true }
                        )
                    }
                    if (onOpenTasks != null) {
                        SettingsSection(title = Strings.t(Strings.tasksTitle)) {
                            SettingsItem(
                                icon = Icons.Default.Schedule,
                                title = Strings.t(Strings.tasksTitle),
                                subtitle = Strings.t(Strings.taskToolsHint),
                                onClick = { onOpenTasks() },
                                modifier = Modifier.onGloballyPositioned {
                                    anchorPositions["tasks"] = it.boundsInRoot().top.toInt()
                                }
                            )
                        }
                    }
                    SettingsSection(title = Strings.t(Strings.notificationsSection)) {
                        SettingsItemWithSwitch(
                            icon = Icons.Default.Notifications,
                            title = Strings.t(Strings.replyInNotification),
                            subtitle = Strings.t(Strings.replyInNotificationSub),
                            checked = cfg.showReplyInNotification,
                            onCheckedChange = { on ->
                                AppSettings.update { it.copy(showReplyInNotification = on) }
                            }
                        )
                    }
                    SettingsSection(title = Strings.t(Strings.assistantSection)) {
                        if (!isDefaultAssistant) {
                            SettingsItem(
                                icon = Icons.Default.AutoAwesome,
                                title = Strings.t(Strings.setDefaultAssistant),
                                subtitle = Strings.t(Strings.setDefaultAssistantSub),
                                onClick = {
                                    val rm = roleManager
                                    if (rm != null && rm.isRoleAvailable(android.app.role.RoleManager.ROLE_ASSISTANT)) {
                                        intentLauncher.launch(
                                            rm.createRequestRoleIntent(
                                                android.app.role.RoleManager.ROLE_ASSISTANT
                                            )
                                        )
                                    } else {
                                        openSystemAssistantSettings()
                                    }
                                }
                            )
                        } else {
                            SettingsItem(
                                icon = Icons.Default.CheckCircle,
                                title = Strings.t(Strings.defaultAssistantOk),
                                subtitle = Strings.t(Strings.defaultAssistantOkSub),
                                onClick = { openSystemAssistantSettings() },
                                trailingArrow = false
                            )
                        }
                    }
                    if (onOpenPromptInspector != null) {
                        // The LAST section of the System tab, right below
                        // "Assistente": "Avancado" holds the prompt inspector
                        // (what the app would send, and its size). The back
                        // button of the inspector lands here.
                        SettingsSection(title = Strings.t(Strings.advanced)) {
                            SettingsItem(
                                icon = Icons.Default.Visibility,
                                title = Strings.t(Strings.promptInspectorTitle),
                                subtitle = Strings.t(Strings.promptInspectorSub),
                                onClick = { onOpenPromptInspector() },
                                modifier = Modifier.onGloballyPositioned {
                                    anchorPositions["prompt_inspector"] = it.boundsInRoot().top.toInt()
                                }
                            )
                        }
                    }
                    BackupSection(
                        onExport = { kind, fileName ->
                            val workspaceReady =
                                com.taboia872.androidassist.tools.Workspace
                                    .isReady(context)
                            if (workspaceReady) {
                                // The workspace folder is the app's own
                                // space: the backup goes straight there,
                                // no file picker needed.
                                try {
                                    com.taboia872.androidassist.backup.BackupStore
                                        .exportToWorkspace(context, kind, fileName)
                                    android.widget.Toast.makeText(
                                        context,
                                        Strings.t(Strings.backupSavedTo) + " " +
                                            com.taboia872.androidassist.backup.BackupStore
                                                .WORKSPACE_BACKUP_FOLDER,
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()
                                } catch (e: Exception) {
                                    android.widget.Toast.makeText(
                                        context,
                                        e.message ?: "?",
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()
                                }
                            } else {
                                pendingBackupKind = kind
                                exportLauncher.launch(fileName)
                            }
                        },
                        onImport = {
                            val workspaceReady =
                                com.taboia872.androidassist.tools.Workspace
                                    .isReady(context)
                            val available =
                                if (workspaceReady)
                                    com.taboia872.androidassist.backup.BackupStore
                                        .listWorkspaceBackups(context)
                                else emptyList()
                            if (available.isNotEmpty()) {
                                // Restore the newest backup of the folder.
                                val name = available.first().first
                                try {
                                    val (kind, data) =
                                        com.taboia872.androidassist.backup.BackupStore
                                            .readFromWorkspace(context, name)
                                    restoreBackupData(context, kind, data)
                                } catch (e: Exception) {
                                    android.widget.Toast.makeText(
                                        context,
                                        e.message ?: "?",
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()
                                }
                            } else {
                                importLauncher.launch(arrayOf("application/json"))
                            }
                        },
                        destination = if (
                            com.taboia872.androidassist.tools.Workspace.isReady(context)
                        ) {
                            Strings.t(Strings.backupDestination) + " " +
                                com.taboia872.androidassist.backup.BackupStore
                                    .WORKSPACE_BACKUP_FOLDER
                        } else null
                    )

                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    if (showProviderDialog) {
        ProviderSelectionDialog(
            currentProviderId = cfg.providerId,
            onProviderSelected = {
                AppSettings.setProvider(it)
                showProviderDialog = false
            },
            onDismiss = { showProviderDialog = false }
        )
    }

    if (showKeyDialog) {
        ProviderKeyDialog(
            providerName = provider.displayName,
            hint = provider.keyHint,
            slot = provider.id,
            onDismiss = { showKeyDialog = false }
        )
    }

    if (showUrlDialog) {
        BaseUrlDialog(
            currentUrl = cfg.baseUrl,
            onUrlSaved = { url ->
                AppSettings.update { it.copy(baseUrl = url.trim()) }
                showUrlDialog = false
            },
            onDismiss = { showUrlDialog = false }
        )
    }

    if (showModelDialog) {
        ModelSelectionDialog(
            baseUrl = cfg.baseUrl,
            apiKey = cfg.apiKey,
            keySlot = provider.id,
            currentModel = cfg.model,
            onModelSelected = { modelId ->
                AppSettings.update { c ->
                    c.copy(
                        model = modelId,
                        // Remember the cloud model: it is the fallback of
                        // a scheduled task when the local server is down.
                        lastCloudModel = if (c.providerId == LlmProviders.LOCAL.id) {
                            c.lastCloudModel
                        } else {
                            modelId
                        }
                    )
                }
                showModelDialog = false
            },
            onDismiss = { showModelDialog = false }
        )
    }

    if (showPromptDialog) {
        SystemPromptDialog(
            currentPrompt = cfg.systemPrompt,
            onPromptSaved = { prompt ->
                AppSettings.update { it.copy(systemPrompt = prompt) }
                showPromptDialog = false
            },
            onDismiss = { showPromptDialog = false }
        )
    }

    if (showVoiceLangDialog) {
        VoiceLanguageDialog(
            currentLanguage = cfg.voiceLanguage,
            onLanguageSelected = { lang ->
                AppSettings.update { it.copy(voiceLanguage = lang) }
                showVoiceLangDialog = false
            },
            onDismiss = { showVoiceLangDialog = false }
        )
    }

    if (showVoiceMethodDialog) {
        VoiceMethodDialog(
            currentMethod = cfg.voiceMethod,
            onMethodSelected = { method ->
                AppSettings.update { it.copy(voiceMethod = method) }
                showVoiceMethodDialog = false
            },
            onDismiss = { showVoiceMethodDialog = false }
        )
    }

    if (showWhisperModelDialog) {
        WhisperModelDialog(
            currentModel = cfg.whisperModel,
            onModelSelected = { model ->
                AppSettings.update { it.copy(whisperModel = model) }
                showWhisperModelDialog = false
            },
            onDismiss = { showWhisperModelDialog = false }
        )
    }

    if (showVoiceGroqKeyDialog) {
        ProviderKeyDialog(
            providerName = "Groq",
            hint = "Free at console.groq.com/keys",
            slot = "groq",
            onDismiss = { showVoiceGroqKeyDialog = false }
        )
    }

    if (showTtsMethodDialog) {
        TtsMethodDialog(
            currentMethod = cfg.ttsMethod,
            onMethodSelected = { method ->
                AppSettings.update { it.copy(ttsMethod = method) }
                showTtsMethodDialog = false
            },
            onDismiss = { showTtsMethodDialog = false }
        )
    }

    if (showFishKeyDialog) {
        ProviderKeyDialog(
            providerName = "FishAudio",
            hint = "Create at fish.audio > API Keys (free dev tier available)",
            slot = "fish",
            onDismiss = { showFishKeyDialog = false }
        )
    }

    if (showFishModelDialog) {
        FishModelDialog(
            currentModel = cfg.fishModel,
            onModelSelected = { model ->
                AppSettings.update { it.copy(fishModel = model) }
                showFishModelDialog = false
            },
            onDismiss = { showFishModelDialog = false }
        )
    }

    if (showFishVoiceDialog) {
        FishVoiceDialog(
            currentVoiceId = cfg.fishVoiceId,
            onVoiceSelected = { id, name ->
                AppSettings.update {
                    it.copy(fishVoiceId = id, fishVoiceName = name)
                }
                showFishVoiceDialog = false
            },
            onDismiss = { showFishVoiceDialog = false }
        )
    }

    if (showSearchEngineDialog) {
        SearchEngineDialog(
            currentEngine = cfg.searchEngine,
            onEngineSelected = { engineId ->
                AppSettings.update { it.copy(searchEngine = engineId) }
                showSearchEngineDialog = false
            },
            onDismiss = { showSearchEngineDialog = false }
        )
    }

    if (showSearchKeyDialog) {
        val engine = SearchEngines.byId(cfg.searchEngine)
        if (engine.keySlot != null) {
            ProviderKeyDialog(
                providerName = engine.name,
                hint = engine.hint,
                slot = engine.keySlot,
                onDismiss = { showSearchKeyDialog = false }
            )
        }
    }

    if (showLanguageDialog) {
        AppLanguageDialog(
            current = cfg.appLanguage,
            onSelected = { lang ->
                AppSettings.update { it.copy(appLanguage = lang) }
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (showMemoriesDialog) {
        MemoriesDialog(onDismiss = { showMemoriesDialog = false })
    }

    if (showAppWhitelistDialog) {
        AppWhitelistDialog(
            onDismiss = { showAppWhitelistDialog = false }
        )
    }

    if (showCalendarDialog) {
        CalendarPickerDialog(
            current = cfg.defaultCalendarId,
            calendars = calendarsList,
            onSelected = { id ->
                AppSettings.update { it.copy(defaultCalendarId = id) }
                showCalendarDialog = false
            },
            onDismiss = { showCalendarDialog = false }
        )
    }

    if (showCalendarModeDialog) {
        CalendarModeDialog(
            current = cfg.calendarMode,
            onSelected = { m ->
                AppSettings.update { it.copy(calendarMode = m) }
                showCalendarModeDialog = false
            },
            onDismiss = { showCalendarModeDialog = false }
        )
    }

    if (showAccentDialog) {
        AccentColorDialog(
            current = cfg.accentColor,
            onSelected = { id ->
                AppSettings.update { it.copy(accentColor = id) }
                showAccentDialog = false
            },
            onDismiss = { showAccentDialog = false }
        )
    }

    if (showThemeDialog) {
        AppThemeDialog(
            current = cfg.appTheme,
            onSelected = { t ->
                AppSettings.update { it.copy(appTheme = t) }
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showTtsLangDialog) {
        TtsLanguageDialog(
            currentLanguage = cfg.ttsLanguage,
            onLanguageSelected = { lang ->
                AppSettings.update { it.copy(ttsLanguage = lang) }
                TtsManager.applyLanguage(lang)
                showTtsLangDialog = false
            },
            onDismiss = { showTtsLangDialog = false }
        )
    }

    if (showSearchCountDialog) {
        SearchCountDialog(
            current = cfg.searchResultCount,
            onSelected = { n ->
                AppSettings.update { it.copy(searchResultCount = n) }
                showSearchCountDialog = false
            },
            onDismiss = { showSearchCountDialog = false }
        )
    }


    if (showMaxToolCallsDialog) {
        MaxToolCallsDialog(
            current = cfg.maxToolCalls,
            onSelected = { n ->
                AppSettings.update { it.copy(maxToolCalls = n) }
                showMaxToolCallsDialog = false
            },
            onDismiss = { showMaxToolCallsDialog = false }
        )
    }

    if (showMaxContextTurnsDialog) {
        MaxContextTurnsDialog(
            current = cfg.maxContextTurns,
            onSelected = { n ->
                AppSettings.update { it.copy(maxContextTurns = n) }
                showMaxContextTurnsDialog = false
            },
            onDismiss = { showMaxContextTurnsDialog = false }
        )
    }

    if (showVoiceSilenceDialog) {
        VoiceSilenceDialog(
            current = cfg.voiceSilenceMs,
            onSelected = { n ->
                AppSettings.update { it.copy(voiceSilenceMs = n) }
                showVoiceSilenceDialog = false
            },
            onDismiss = { showVoiceSilenceDialog = false }
        )
    }
    if (showSearchRegionDialog) {
        SearchRegionDialog(
            current = cfg.searchRegion,
            onSelected = { r ->
                AppSettings.update { it.copy(searchRegion = r) }
                showSearchRegionDialog = false
            },
            onDismiss = { showSearchRegionDialog = false }
        )
    }

    if (showSearchFreshnessDialog) {
        SearchFreshnessDialog(
            current = cfg.searchFreshness,
            onSelected = { f ->
                AppSettings.update { it.copy(searchFreshness = f) }
                showSearchFreshnessDialog = false
            },
            onDismiss = { showSearchFreshnessDialog = false }
        )
    }

    if (showPersonaDialog) {
        PersonaDialog(
            activeId = cfg.activePersonaId,
            onDismiss = { showPersonaDialog = false }
        )
    }
}

// ---------------------------------------------------------------- components

@Composable
private fun SettingsCategoryTabs(
    selectedCategory: SettingsCategory,
    onCategorySelected: (SettingsCategory) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SettingsCategory.entries.forEach { category ->
            FilterChip(
                selected = selectedCategory == category,
                onClick = { onCategorySelected(category) },
                label = { Text(category.label) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsOverviewCard(
    personaName: String,
    hasPersonas: Boolean,
    onPersonaClick: () -> Unit,
    provider: String,
    model: String,
    keyStatus: String
) {
    ElevatedCard(
        onClick = onPersonaClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 2.dp, end = 16.dp, bottom = 4.dp),
        shape = MaterialTheme.shapes.extraLarge,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Face,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        personaName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        if (hasPersonas) Strings.t(Strings.tapToSwitchPersona) else keyStatus,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                    )
                }
                if (hasPersonas) {
                    Icon(
                        Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsStatusChip(
                    icon = Icons.Default.Cloud,
                    label = provider,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            SettingsStatusChip(
                icon = Icons.Default.SmartToy,
                label = model,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SettingsStatusChip(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.defaultMinSize(minHeight = 40.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.08f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
    ) {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp)
        )
        Surface(
            modifier = Modifier.padding(horizontal = 16.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 0.dp
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailingArrow: Boolean = true,
    /** Lets the caller measure the item (the scroll anchors). */
    modifier: Modifier = Modifier
) {
    ListItem(
        modifier = modifier,
        headlineContent = {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        trailingContent = {
            if (trailingArrow) {
                Icon(
                    Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                )
            }
        },
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .clip(MaterialTheme.shapes.large)
            .defaultMinSize(minHeight = 72.dp)
            .clickable(onClick = onClick)
    )
}

/** Settings row with a trailing Switch (visual language of the base app). */
@Composable
private fun SettingsItemWithSwitch(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    ListItem(
        headlineContent = {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        trailingContent = {
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        },
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .clip(MaterialTheme.shapes.large)
            .defaultMinSize(minHeight = 72.dp)
            .clickable { onCheckedChange(!checked) }
    )
}

// ------------------------------------------------------------------- dialogs

@Composable
private fun ProviderSelectionDialog(
    currentProviderId: String,
    onProviderSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val cfg by AppSettings.config.collectAsState()
    var endpoints by remember(cfg.customEndpoints) { mutableStateOf(AppSettings.customEndpointList()) }
    var editing by remember { mutableStateOf<AppSettings.CustomEndpoint?>(null) }
    var newName by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }
    var addingNew by remember { mutableStateOf(false) }

    fun refresh() { endpoints = AppSettings.customEndpointList() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(Strings.cloudProvider), style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                LlmProviders.ALL.filter { it.id != "custom" }.forEach { p ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onProviderSelected(p.id) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentProviderId == p.id,
                            onClick = { onProviderSelected(p.id) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(p.displayName, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                p.defaultBaseUrl.removePrefix("https://"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                // Saved custom endpoints — selectable, editable, deletable
                Text(
                    Strings.t(Strings.customEndpointsTitle),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                endpoints.forEach { ep ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentProviderId == "custom" && ep.id == activeCustomEndpointId(),
                            onClick = {
                                AppSettings.selectCustomEndpoint(ep.id)
                                onProviderSelected("custom")
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ep.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                ep.baseUrl.removePrefix("https://").removePrefix("http://"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = {
                            editing = ep
                            newName = ep.name
                            newUrl = ep.baseUrl
                        }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Edit, Strings.t(Strings.rename), modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = {
                            AppSettings.deleteCustomEndpoint(ep.id)
                            refresh()
                        }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Default.Delete, Strings.t(Strings.delete),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Add / edit form
                if (editing != null || addingNew) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(Strings.t(Strings.nameLabel)) },
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = newUrl,
                        onValueChange = { newUrl = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(Strings.t(Strings.baseUrl)) },
                        placeholder = { Text("http://192.168.0.10:11434/v1") },
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            if (newUrl.isNotBlank()) {
                                AppSettings.saveCustomEndpoint(editing?.id, newName, newUrl)
                                editing = null
                                addingNew = false
                                newName = ""; newUrl = ""
                                refresh()
                            }
                        }) { Text(Strings.t(Strings.save)) }
                        TextButton(onClick = { editing = null; addingNew = false; newName = ""; newUrl = "" }) {
                            Text(Strings.t(Strings.cancel))
                        }
                    }
                } else {
                    TextButton(onClick = { addingNew = true }) {
                        Text(Strings.t(Strings.addEndpoint))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(Strings.cancel)) }
        }
    )
}

/** Marks the saved endpoint whose URL matches the active baseUrl. */
private fun activeCustomEndpointId(): String {
    val cur = AppSettings.config.value.baseUrl
    return AppSettings.customEndpointList().firstOrNull { it.baseUrl == cur }?.id ?: ""
}

/**
 * API KEY MANAGER for one slot: several keys can be saved in the SAME
 * server, and the rotation strategy decides which one is used.
 *
 * The dialog lists the saved keys (masked), lets the user add a new one,
 * remove one, and pick the GLOBAL rotation strategy.
 */
@Composable
private fun ProviderKeyDialog(
    providerName: String,
    hint: String,
    slot: String,
    onDismiss: () -> Unit
) {
    val cfg by AppSettings.config.collectAsState()
    val keys = AppSettings.keysFor(slot)
    var newKey by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf<String?>(null) }
    var showStrategy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$providerName ${Strings.t(Strings.apiKeyItem)}") },
        text = {
            Column {
                Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                // --- rotation strategy -----------------------------------
                SettingsItem(
                    icon = Icons.Default.Tune,
                    title = Strings.t(Strings.keyRotationTitle),
                    subtitle = keyRotationDescription(cfg.keyRotationStrategy),
                    onClick = { showStrategy = true },
                    trailingArrow = true
                )
                Spacer(modifier = Modifier.height(6.dp))

                // --- saved keys ------------------------------------------
                if (keys.isEmpty()) {
                    Text(
                        Strings.t(Strings.noKeysSaved),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    keys.forEachIndexed { index, key ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${Strings.t(Strings.keyNumber)} ${index + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    if (visible) key else maskKey(key),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = {
                                confirmDelete = key
                            }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = Strings.t(Strings.remove)
                                )
                            }
                        }
                    }
                    if (keys.size > 1) {
                        Text(
                            Strings.t(Strings.keyRotationHint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                // --- add a new key ---------------------------------------
                OutlinedTextField(
                    value = newKey,
                    onValueChange = { newKey = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(Strings.t(Strings.addKey)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    visualTransformation = if (visible) VisualTransformation.None
                    else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = Strings.t(Strings.toggle)
                            )
                        }
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newKey.isNotBlank()) {
                        AppSettings.addApiKey(slot, newKey)
                        newKey = ""
                    }
                },
                enabled = newKey.isNotBlank()
            ) { Text(Strings.t(Strings.addKey)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(Strings.close)) }
        }
    )

    if (confirmDelete != null) {
        val keyToDelete = confirmDelete!!
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text(Strings.t(Strings.removeKeyQ)) },
            text = { Text(Strings.t(Strings.removeKeyConfirm)) },
            confirmButton = {
                Button(onClick = {
                    AppSettings.removeApiKey(slot, keyToDelete)
                    confirmDelete = null
                }) { Text(Strings.t(Strings.remove)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) {
                    Text(Strings.t(Strings.cancel))
                }
            }
        )
    }

    if (showStrategy) {
        KeyRotationStrategyDialog(
            current = cfg.keyRotationStrategy,
            onStrategySelected = { s ->
                AppSettings.setKeyRotationStrategy(s)
                showStrategy = false
            },
            onDismiss = { showStrategy = false }
        )
    }
}

/** Human description of a rotation strategy. */
private fun keyRotationDescription(strategy: String): String = when (strategy) {
    KeyRotation.ROUND_ROBIN -> Strings.t(Strings.rotRoundRobinDesc)
    KeyRotation.RANDOM -> Strings.t(Strings.rotRandomDesc)
    KeyRotation.LAST_USED -> Strings.t(Strings.rotLastUsedDesc)
    KeyRotation.LAST_UNUSED -> Strings.t(Strings.rotLastUnusedDesc)
    else -> Strings.t(Strings.rotRoundRobinDesc)
}

/** Mask a key: keep the first 4 and the last 4 characters. */
private fun maskKey(key: String): String {
    if (key.length <= 10) return "•".repeat(key.length)
    return key.take(4) + "…" + key.takeLast(4)
}

/** Picker of the GLOBAL key rotation strategy. */
@Composable
private fun KeyRotationStrategyDialog(
    current: String,
    onStrategySelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        KeyRotation.ROUND_ROBIN to Strings.t(Strings.rotRoundRobin),
        KeyRotation.RANDOM to Strings.t(Strings.rotRandom),
        KeyRotation.LAST_USED to Strings.t(Strings.rotLastUsed),
        KeyRotation.LAST_UNUSED to Strings.t(Strings.rotLastUnused)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(Strings.keyRotationTitle)) },
        text = {
            Column {
                options.forEach { (id, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onStrategySelected(id) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = current == id,
                            onClick = { onStrategySelected(id) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                keyRotationDescription(id),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(Strings.close)) }
        }
    )
}

@Composable
private fun BaseUrlDialog(
    currentUrl: String,
    onUrlSaved: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var url by remember { mutableStateOf(currentUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(Strings.baseUrl)) },
        text = {
            Column {
                Text(
                    Strings.t(Strings.openaiCompatibleHint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(Strings.t(Strings.baseUrl)) },
                    placeholder = { Text("http://192.168.0.10:11434/v1") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        },
        confirmButton = {
            Button(onClick = { onUrlSaved(url) }) { Text(Strings.t(Strings.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(Strings.cancel)) }
        }
    )
}

/**
 * THE model picker: fetches the live catalog from the ACTIVE server with a
 * refresh button, search filter (OpenRouter has 300+ entries), free/premium
 * grouping, vision chips, and a manual-ID fallback.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModelSelectionDialog(
    baseUrl: String,
    apiKey: String,
    keySlot: String,
    currentModel: String,
    onModelSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var models by remember { mutableStateOf<List<ModelInfo>?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var showCustomInput by remember { mutableStateOf(false) }
    var sortBy by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    fun load(force: Boolean) {
        loading = true
        error = null
        scope.launch {
            ModelCatalog.fetch(baseUrl, apiKey, forceRefresh = force, slot = keySlot).fold(
                onSuccess = { models = it },
                onFailure = { error = it.message }
            )
            loading = false
        }
    }

    // Auto-fetch on open (cache makes reopening instant)
    LaunchedEffect(baseUrl, apiKey) { load(force = false) }

    if (showCustomInput) {
        CustomModelDialog(
            currentCustomModel = currentModel,
            onModelSaved = { modelId ->
                if (modelId.isNotBlank()) onModelSelected(modelId.trim())
            },
            onDismiss = { showCustomInput = false }
        )
        return
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.8f),
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 6.dp
        ) {
            Column {
                TopAppBar(
                    title = { Text(Strings.t(Strings.selectModel)) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, Strings.t(Strings.close))
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { load(force = true) },
                            enabled = !loading
                        ) {
                            Icon(Icons.Default.Refresh, Strings.t(Strings.refreshCatalogBtn))
                        }
                    }
                )

                // Search/filter — essential for OpenRouter-sized catalogs
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    placeholder = { Text(Strings.t(Strings.filterModels)) },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
                // Sort: alphabetical | context | capability
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = sortBy == 0,
                        onClick = { sortBy = 0 },
                        label = { Text(Strings.t(Strings.sortByName)) }
                    )
                    FilterChip(
                        selected = sortBy == 1,
                        onClick = { sortBy = 1 },
                        label = { Text(Strings.t(Strings.sortByContext)) }
                    )
                    FilterChip(
                        selected = sortBy == 2,
                        onClick = { sortBy = 2 },
                        label = { Text(Strings.t(Strings.sortByCapability)) }
                    )
                }

                when {
                    loading -> Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                Strings.t(Strings.loadingModels),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    error != null -> Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.Cloud,
                                null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "${Strings.t(Strings.couldNotLoadModels)}\n$error",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { load(force = true) }) {
                                    Icon(Icons.Default.Refresh, null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(Strings.t(Strings.retry))
                                }
                                OutlinedButton(onClick = { showCustomInput = true }) {
                                    Text(Strings.t(Strings.typeModelIdButton))
                                }
                            }
                        }
                    }

                    else -> {
                        val all = models.orEmpty()
                        val q = query.trim().lowercase()
                        val filtered = if (q.isEmpty()) all
                        else all.filter {
                            it.id.lowercase().contains(q) || it.name.lowercase().contains(q)
                        }
                        // Sort modes: name, context size, capability score
                        val sorted = when (sortBy) {
                            1 -> filtered.sortedByDescending { it.contextLength }
                            2 -> filtered.sortedWith(
                                compareByDescending<ModelInfo> { it.capabilityScore }
                                    .thenByDescending { it.contextLength }
                            )
                            else -> filtered.sortedBy { it.name.lowercase() }
                        }

                        if (sorted.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (all.isEmpty()) Strings.t(Strings.noModelsAvailable)
                                    else "${Strings.t(Strings.noModelsMatch)} \"$query\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(modifier = Modifier.weight(1f)) {
                                // ONE flat uniform list, sort applied — free/premium
                                // only matters on OpenRouter and is already part
                                // of each model's capability line.
                                items(sorted) { model ->
                                    ModelItem(
                                        model = model,
                                        isSelected = model.id == currentModel,
                                        onClick = { onModelSelected(model.id) }
                                    )
                                }

                                item {
                                    ListItem(
                                        headlineContent = {
                                            Text(
                                                Strings.t(Strings.customModel),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        },
                                        supportingContent = {
                                            Text(
                                                if (currentModel.isNotBlank()) "${Strings.t(Strings.current)} $currentModel"
                                                else Strings.t(Strings.typeModelId)
                                            )
                                        },
                                        leadingContent = {
                                            RadioButton(
                                                selected = false,
                                                onClick = { showCustomInput = true }
                                            )
                                        },
                                        modifier = Modifier
                                            .clickable { showCustomInput = true }
                                            .padding(vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = models != null) {
                    Text(
                        "${models?.size ?: 0} ${Strings.t(Strings.modelsLiveFromServer)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Compact model row: name + one uniform capability line (context, vision,
 * audio, price-when-OpenRouter). No icon chips — dense list (user request).
 */
@Composable
private fun ModelItem(
    model: ModelInfo,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = {
            Text(
                model.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            Text(
                model.desc.ifBlank { model.id },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingContent = {
            RadioButton(selected = isSelected, onClick = onClick)
        },
        colors = ListItemDefaults.colors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 1.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
    )
}

@Composable
private fun CustomModelDialog(
    currentCustomModel: String,
    onModelSaved: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var modelId by remember { mutableStateOf(currentCustomModel) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(Strings.customModelTitle)) },
        text = {
            Column {
                Text(
                    Strings.t(Strings.enterModelId),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = modelId,
                    onValueChange = { modelId = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(Strings.t(Strings.modelIdLabel)) },
                    placeholder = { Text(Strings.t(Strings.providerSlashModel)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        },
        confirmButton = {
            Button(onClick = { onModelSaved(modelId) }) { Text(Strings.t(Strings.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(Strings.cancel)) }
        }
    )
}

@Composable
private fun SystemPromptDialog(
    currentPrompt: String,
    onPromptSaved: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var prompt by remember { mutableStateOf(currentPrompt) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.7f),
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                Text(Strings.t(Strings.systemPrompt), style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    Strings.t(Strings.promptBehaves),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    label = { Text(Strings.t(Strings.systemPrompt)) },
                    placeholder = { Text(Strings.t(Strings.enterInstructions)) },
                    shape = RoundedCornerShape(16.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            prompt = "You are a helpful, concise assistant. Always reply in the user's language."
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(Strings.t(Strings.reset)) }
                    Button(
                        onClick = { onPromptSaved(prompt) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(Strings.t(Strings.save)) }
                }
            }
        }
    }
}

/** Common Whisper languages; empty choice = system locale. */
@Composable
private fun VoiceLanguageDialog(
    currentLanguage: String,
    onLanguageSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val languages = listOf(
        "" to Strings.t(Strings.systemDefault),
        "pt" to Strings.t(Strings.langPortuguese),
        "en" to Strings.t(Strings.langEnglish),
        "es" to Strings.t(Strings.langSpanish),
        "fr" to Strings.t(Strings.langFrench),
        "de" to Strings.t(Strings.langGerman),
        "it" to Strings.t(Strings.langItalian),
        "ja" to Strings.t(Strings.langJapanese),
        "ko" to Strings.t(Strings.langKorean),
        "zh" to Strings.t(Strings.langChinese),
        "ru" to Strings.t(Strings.langRussian)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(Strings.recognitionLanguageTitle)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                languages.forEach { (code, name) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLanguageSelected(code) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentLanguage == code,
                            onClick = { onLanguageSelected(code) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(Strings.cancel)) }
        }
    )
}

/** Voice input engine: system recognizer vs Groq Whisper. */
@Composable
private fun VoiceMethodDialog(
    currentMethod: String,
    onMethodSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val methods = listOf(
        Triple("system", Strings.t(Strings.systemRecognizer), Strings.t(Strings.systemRecognizerSub)),
        Triple("groq", Strings.t(Strings.groqWhisper), Strings.t(Strings.groqWhisperSub))
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(Strings.speechRecognition)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                methods.forEach { (id, name, description) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onMethodSelected(id) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentMethod == id,
                            onClick = { onMethodSelected(id) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(Strings.cancel)) }
        }
    )
}

/** Groq Whisper transcription model. */
@Composable
private fun WhisperModelDialog(
    currentModel: String,
    onModelSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val models = listOf(
        Triple("whisper-large-v3", "whisper-large-v3", Strings.t(Strings.mostAccurate)),
        Triple("whisper-large-v3-turbo", "whisper-large-v3-turbo", Strings.t(Strings.fasterSlightlyLess))
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(Strings.whisperModelItem)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                models.forEach { (id, name, description) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onModelSelected(id) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentModel == id,
                            onClick = { onModelSelected(id) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(Strings.cancel)) }
        }
    )
}

/** Speech output engine: system TTS or FishAudio online. */
@Composable
private fun TtsMethodDialog(
    currentMethod: String,
    onMethodSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val methods = listOf(
        Triple("system", Strings.t(Strings.systemTts), Strings.t(Strings.systemTtsSub)),
        Triple("fish", Strings.t(Strings.fishAudio), Strings.t(Strings.fishAudioSub))
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(Strings.speechEngine)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                methods.forEach { (id, name, description) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onMethodSelected(id) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentMethod == id,
                            onClick = { onMethodSelected(id) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(Strings.cancel)) }
        }
    )
}

/** FishAudio synthesis model (header param). */
@Composable
private fun FishModelDialog(
    currentModel: String,
    onModelSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val models = listOf(
        Triple("s2.1-pro-free", "s2.1-pro-free", Strings.t(Strings.fishModelS21Free)),
        Triple("s2.1-pro", "s2.1-pro", Strings.t(Strings.fishModelS21)),
        Triple("s2-pro", "s2-pro", Strings.t(Strings.fishModelS2pro)),
        Triple("speech-1.5", "speech-1.5", Strings.t(Strings.fishModelLegacy))
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(Strings.fishModelItem)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                models.forEach { (id, name, description) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onModelSelected(id) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentModel == id,
                            onClick = { onModelSelected(id) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(Strings.cancel)) }
        }
    )
}

/**
 * FishAudio voice picker: FAVORITES section pinned on top (no fetch
 * needed), then the live catalog from GET /model with language filter
 * and name search, plus the manual reference_id fallback.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FishVoiceDialog(
    currentVoiceId: String,
    onVoiceSelected: (id: String, name: String) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var voices by remember { mutableStateOf<List<FishVoice>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var manualInput by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var langFilter by remember { mutableStateOf("") }
    var page by remember { mutableStateOf(1) }
    var hasMore by remember { mutableStateOf(false) }
    var favorites by remember { mutableStateOf(AppSettings.fishFavoriteList()) }

    fun refreshFavorites() {
        favorites = AppSettings.fishFavoriteList()
    }

    // Load a page from the server. Server-side search via title= param;
    // append=true keeps previous items (Load more).
    suspend fun loadPage(search: String, lang: String, pageNumber: Int, append: Boolean) {
        loading = true
        error = null
        FishTts.listVoices(lang, search, pageNumber).fold(
            onSuccess = { pageData ->
                voices = if (append) voices + pageData.voices else pageData.voices
                hasMore = pageData.hasMore
                page = pageNumber
            },
            onFailure = { e ->
                error = e.message
            }
        )
        loading = false
    }

    // Reload (page 1) whenever language filter or the typed search changes
    LaunchedEffect(langFilter, query) {
        kotlinx.coroutines.delay(350)  // debounce typing
        loadPage(query.trim(), langFilter, 1, append = false)
    }

    if (manualInput) {
        AlertDialog(
            onDismissRequest = { manualInput = false },
            title = { Text(Strings.t(Strings.voiceIdLabel)) },
            text = {
                Column {
                    Text(
                        "fish.audio/m/...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    var id by remember { mutableStateOf(currentVoiceId) }
                    OutlinedTextField(
                        value = id,
                        onValueChange = { id = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { onVoiceSelected(id.trim(), Strings.t(Strings.customVoice)) }) {
                        Text(Strings.t(Strings.save))
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { manualInput = false }) {
                    Text(Strings.t(Strings.cancel))
                }
            }
        )
        return
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.85f),
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 6.dp
        ) {
            Column {
                TopAppBar(
                    title = { Text(Strings.t(Strings.selectVoice)) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, Strings.t(Strings.close))
                        }
                    }
                )

                // Language filter + search row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = langFilter.isBlank(),
                        onClick = { langFilter = "" },
                        label = { Text(Strings.t(Strings.all)) }
                    )
                    FilterChip(
                        selected = langFilter == "pt",
                        onClick = { langFilter = "pt" },
                        label = { Text("PT") }
                    )
                    FilterChip(
                        selected = langFilter == "en",
                        onClick = { langFilter = "en" },
                        label = { Text("EN") }
                    )
                    FilterChip(
                        selected = langFilter == "es",
                        onClick = { langFilter = "es" },
                        label = { Text("ES") }
                    )
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    placeholder = { Text(Strings.t(Strings.filterByName)) },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )

                LazyColumn(modifier = Modifier.weight(1f)) {
                    // Default voice option
                    item {
                        ListItem(
                            headlineContent = {
                                Text(Strings.t(Strings.platformDefaultVoice))
                            },
                            supportingContent = {
                                Text(Strings.t(Strings.referenceId))
                            },
                            leadingContent = {
                                RadioButton(
                                    selected = currentVoiceId.isBlank(),
                                    onClick = { onVoiceSelected("", "") }
                                )
                            },
                            modifier = Modifier.clickable { onVoiceSelected("", "") }
                        )
                    }

                    // Favorites section — pinned, no fetch needed
                    if (favorites.isNotEmpty()) {
                        item {
                            Text(
                                Strings.t(Strings.favorites),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(
                                    start = 16.dp, end = 16.dp, top = 8.dp
                                )
                            )
                        }
                        items(favorites.map { FishVoice(it.first, it.second) }) { v ->
                            VoiceRow(
                                voice = v,
                                selected = currentVoiceId == v.id,
                                isFavorite = true,
                                onSelect = onVoiceSelected,
                                onToggleFavorite = {
                                    AppSettings.toggleFishFavorite(v.id, v.title)
                                    refreshFavorites()
                                }
                            )
                        }
                    }

                    // Live catalog section
                    item {
                        Text(
                            if (langFilter.isBlank()) "Catalog"
                            else "Language: $langFilter",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(
                                start = 16.dp, end = 16.dp, top = 8.dp
                            )
                        )
                    }
                    when {
                        loading -> item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                        error != null -> item {
                            Text(
                                "${Strings.t(Strings.couldNotListVoices)} $error",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                        else -> {
                            items(voices) { v ->
                                VoiceRow(
                                    voice = v,
                                    selected = currentVoiceId == v.id,
                                    isFavorite = AppSettings.isFishFavorite(v.id),
                                    onSelect = onVoiceSelected,
                                    onToggleFavorite = {
                                        AppSettings.toggleFishFavorite(v.id, v.title)
                                        refreshFavorites()
                                    }
                                )
                            }
                            if (hasMore && !loading) {
                                item {
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                loadPage(query.trim(), langFilter, page + 1, append = true)
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    ) { Text(Strings.t(Strings.loadMore)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceRow(
    voice: FishVoice,
    selected: Boolean,
    isFavorite: Boolean,
    onSelect: (id: String, name: String) -> Unit,
    onToggleFavorite: () -> Unit
) {
    ListItem(
        headlineContent = {
            Text(voice.title, style = MaterialTheme.typography.bodyLarge)
        },
        leadingContent = {
            RadioButton(selected = selected, onClick = { onSelect(voice.id, voice.title) })
        },
        trailingContent = {
            IconButton(onClick = onToggleFavorite, modifier = Modifier.size(32.dp)) {
                Icon(
                    if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                    if (isFavorite) Strings.t(Strings.unfavorite) else Strings.t(Strings.favorite),
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        },
        colors = ListItemDefaults.colors(
            containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable { onSelect(voice.id, voice.title) }
    )
}

/** Web search engine picker with per-engine privacy notes. */
@Composable
private fun SearchEngineDialog(
    currentEngine: String,
    onEngineSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(Strings.searchEngine)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                SearchEngines.ALL.forEach { engine ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEngineSelected(engine.id) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentEngine == engine.id,
                            onClick = { onEngineSelected(engine.id) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(engine.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                engine.privacy,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                if (engine.keySlot == null) Strings.t(Strings.noApiKeyNeeded)
                                else SearchEngines.isConfigured(engine.id).let {
                                    if (it) Strings.t(Strings.keyConfigured) else engine.hint
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(Strings.cancel)) }
        }
    )
}

/**
 * Persona manager: switch the active persona, save the current config as a
 * new persona, rename or delete saved ones. The current settings edit the
 * ACTIVE persona in place — configure first, then save/switch.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PersonaDialog(
    activeId: String,
    onDismiss: () -> Unit
) {
    var personas by remember { mutableStateOf(AppSettings.personas()) }
    var newName by remember { mutableStateOf("") }
    var renaming by remember { mutableStateOf<String?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(Strings.personas)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    Strings.t(Strings.personaSubtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                personas.forEach { p ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = p.id == activeId,
                            onClick = {
                                AppSettings.switchPersona(p.id)
                                onDismiss()
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "${LlmProviders.byId(p.providerId).displayName} • " +
                                    p.model.ifBlank { Strings.t(Strings.noModel) },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (p.id == activeId) {
                            IconButton(onClick = {
                                renaming = p.id
                                renameText = p.name
                            }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    Icons.Default.Edit, Strings.t(Strings.rename),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        IconButton(onClick = { deleting = p.id }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Default.Delete, Strings.t(Strings.delete),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (renaming != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(Strings.t(Strings.newName)) },
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            AppSettings.updatePersona(renaming!!, renameText)
                            personas = AppSettings.personas()
                            renaming = null
                        }) { Text(Strings.t(Strings.saveName)) }
                        TextButton(onClick = { renaming = null }) { Text(Strings.t(Strings.cancel)) }
                    }
                }

                if (deleting != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        Strings.t(Strings.deletePersonaQ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                AppSettings.deletePersona(deleting!!)
                                personas = AppSettings.personas()
                                deleting = null
                            },
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error
                            )
                        ) { Text(Strings.t(Strings.delete)) }
                        TextButton(onClick = { deleting = null }) { Text(Strings.t(Strings.cancel)) }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    Strings.t(Strings.saveCurrentAsPersona),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(Strings.t(Strings.namePlaceholder)) },
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            AppSettings.createPersona(newName)
                            newName = ""
                            onDismiss()
                        }
                    },
                    enabled = newName.isNotBlank()
                ) { Text(Strings.t(Strings.savePersona)) }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(Strings.close)) }
        }
    )
}

/** App UI language picker: system default, English, Português (Brasil). */
@Composable
private fun AppLanguageDialog(
    current: String,
    onSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val langs = listOf(
        Triple("", Strings.t(Strings.systemDefault), Strings.t(Strings.followsDevice)),
        Triple("en", "English", ""),
        Triple("pt", "Português (Brasil)", "")
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(Strings.appLanguage)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                langs.forEach { (code, name, description) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelected(code) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = current == code,
                            onClick = { onSelected(code) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(name, style = MaterialTheme.typography.bodyLarge)
                            if (description.isNotBlank()) {
                                Text(
                                    description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(Strings.cancel)) }
        }
    )
}

/** Human names for the DDG/Brave region codes. */
private fun regionName(code: String): String = when (code) {
    "br" -> "Brasil"
    "us" -> "United States"
    "uk" -> "United Kingdom"
    "pt" -> "Portugal"
    "es" -> "España"
    "fr" -> "France"
    "de" -> "Deutschland"
    "it" -> "Italia"
    "jp" -> "Japan"
    "mx" -> "México"
    "ar" -> "Argentina"
    else -> code
}

/** Result count picker: 1..10 */
@Composable
private fun SearchCountDialog(
    current: Int,
    onSelected: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(Strings.resultCount)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                (1..10).forEach { n ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelected(n) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = current == n, onClick = { onSelected(n) })
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(n.toString(), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(Strings.cancel)) }
        }
    )
}

/** Region picker: system default + common countries. */
@Composable
private fun SearchRegionDialog(
    current: String,
    onSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(Strings.searchRegionLabel)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                listOf(
                    "" to Strings.t(Strings.systemDefault),
                    "br" to "Brasil",
                    "us" to "United States",
                    "uk" to "United Kingdom",
                    "pt" to "Portugal",
                    "es" to "España",
                    "fr" to "France",
                    "de" to "Deutschland",
                    "it" to "Italia",
                    "jp" to "Japan",
                    "mx" to "México",
                    "ar" to "Argentina"
                ).forEach { (code, name) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelected(code) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = current == code, onClick = { onSelected(code) })
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(Strings.cancel)) }
        }
    )
}

/** Freshness picker. */
@Composable
private fun SearchFreshnessDialog(
    current: String,
    onSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        "" to Strings.t(Strings.freshAny),
        "day" to Strings.t(Strings.freshDay),
        "week" to Strings.t(Strings.freshWeek),
        "month" to Strings.t(Strings.freshMonth)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(Strings.searchFreshnessLabel)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { (code, name) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelected(code) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = current == code, onClick = { onSelected(code) })
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(Strings.cancel)) }
        }
    )
}

/** TTS synthesis language — INDEPENDENT of the recognition language. */
@Composable
private fun TtsLanguageDialog(
    currentLanguage: String,
    onLanguageSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val languages = listOf(
        "" to Strings.t(Strings.systemDefault),
        "pt" to Strings.t(Strings.langPortuguese),
        "en" to Strings.t(Strings.langEnglish),
        "es" to Strings.t(Strings.langSpanish),
        "fr" to Strings.t(Strings.langFrench),
        "de" to Strings.t(Strings.langGerman),
        "it" to Strings.t(Strings.langItalian),
        "ja" to Strings.t(Strings.langJapanese),
        "ko" to Strings.t(Strings.langKorean),
        "zh" to Strings.t(Strings.langChinese),
        "ru" to Strings.t(Strings.langRussian)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(Strings.synthesisLanguage)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                languages.forEach { (code, name) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLanguageSelected(code) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentLanguage == code,
                            onClick = { onLanguageSelected(code) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(Strings.cancel)) }
        }
    )
}

/** App theme picker: dynamic (Material You) / light / dark / system. */
@Composable
private fun AppThemeDialog(
    current: String,
    onSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(Strings.appThemeLabel)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                listOf(
                    "" to Strings.t(Strings.themeSystem),
                    "dynamic" to Strings.t(Strings.themeDynamic),
                    "light" to Strings.t(Strings.themeLight),
                    "dark" to Strings.t(Strings.themeDark)
                ).forEach { (code, name) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelected(code) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = current == code,
                            onClick = { onSelected(code) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(Strings.cancel)) }
        }
    )
}

/** Human name of an accent id. */
private fun accentName(id: String): String = when (id) {
    "teal" -> "Teal"
    "blue" -> "Blue"
    "purple" -> "Purple"
    "pink" -> "Pink"
    "red" -> "Red"
    "orange" -> "Orange"
    "green" -> "Green"
    else -> Strings.t(Strings.accentDefault)
}

/** Accent color picker: swatches for each preset. */
@Composable
private fun AccentColorDialog(
    current: String,
    onSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(Strings.accentColorLabel)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                // default = teal identity of the app
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelected("") }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = current.isEmpty(), onClick = { onSelected("") })
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(Strings.t(Strings.accentDefault), style = MaterialTheme.typography.bodyLarge)
                }
                // presets
                com.taboia872.androidassist.ui.theme.ACCENT_PRESETS
                    .filter { it.first.isNotEmpty() }
                    .forEach { (id, color) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelected(id) }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = current == id,
                                onClick = { onSelected(id) }
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(color ?: MaterialTheme.colorScheme.primary)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(accentName(id), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(Strings.cancel)) }
        }
    )
}

/** List writable system calendars: (id, display name). */
private fun listSystemCalendars(context: android.content.Context): List<Pair<Long, String>> {
    return try {
        val uri = android.provider.CalendarContract.Calendars.CONTENT_URI
        context.contentResolver.query(
            uri,
            arrayOf(
                android.provider.CalendarContract.Calendars._ID,
                android.provider.CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
                android.provider.CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL
            ),
            null, null,
            android.provider.CalendarContract.Calendars.CALENDAR_DISPLAY_NAME + " ASC"
        )?.use { c ->
            val out = mutableListOf<Pair<Long, String>>()
            // Start at the FIRST row: a bare moveToNext() skips it.
            if (c.moveToFirst()) {
                do {
                    val access = c.getInt(2)
                    // only calendars we can write to (owner/editor/contributor)
                    if (access >= android.provider.CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR) {
                        out.add(c.getLong(0) to c.getString(1))
                    }
                } while (c.moveToNext())
            }
            out
        } ?: emptyList()
    } catch (e: SecurityException) {
        emptyList()
    } catch (e: Exception) {
        emptyList()
    }
}

/**
 * Name of the picked calendar id. The remembered list is empty right after
 * re-entering Settings (the "id 1" label bug) — query the provider directly
 * when permission is granted, fallback to the list, then to a hint.
 */
private fun currentCalendarName(
    context: android.content.Context,
    id: Long,
    known: List<Pair<Long, String>>
): String {
    if (id <= 0) return Strings.t(Strings.pickCalendar)
    known.firstOrNull { it.first == id }?.let { return it.second }
    if (context.checkSelfPermission(android.Manifest.permission.READ_CALENDAR) ==
        android.content.pm.PackageManager.PERMISSION_GRANTED
    ) {
        try {
            val uri = android.provider.CalendarContract.Calendars.CONTENT_URI
            context.contentResolver.query(
                uri,
                arrayOf(android.provider.CalendarContract.Calendars.CALENDAR_DISPLAY_NAME),
                "${android.provider.CalendarContract.Calendars._ID} = ?",
                arrayOf(id.toString()),
                null
            )?.use { c ->
                if (c.moveToFirst() && !c.getString(0).isNullOrBlank()) return c.getString(0)
            }
        } catch (e: Exception) {
        }
    }
    return "id $id"
}

/** System-calendar picker (direct-save mode). */
@Composable
private fun CalendarPickerDialog(
    current: Long,
    calendars: List<Pair<Long, String>>,
    onSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(Strings.defaultCalendarLabel)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (calendars.isEmpty()) {
                    Text(
                        Strings.t(Strings.noWritableCalendars),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                calendars.forEach { (id, name) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelected(id) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = current == id, onClick = { onSelected(id) })
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(Strings.cancel)) }
        }
    )
}

/** Calendar save-mode picker: direct (hands-free) or confirm-in-app. */
@Composable
private fun CalendarModeDialog(
    current: String,
    onSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        "direct" to Strings.t(Strings.calendarModeDirect),
        "confirm" to Strings.t(Strings.calendarModeConfirm)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(Strings.calendarModeLabel)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    Strings.t(Strings.calendarModeHint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                options.forEach { (code, name) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelected(code) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = current == code,
                            onClick = { onSelected(code) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(Strings.cancel)) }
        }
    )
}

/**
 * open_app whitelist: every launchable app with a star switch. Unstarred-
 * empty list = allow ALL (default); starring any app switches to allow-list
 * mode where only starred apps can be opened by the model.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppWhitelistDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var allowed by remember { mutableStateOf(AppSettings.allowedAppList()) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val pm = context.packageManager
        val mainIntent = android.content.Intent(android.content.Intent.ACTION_MAIN)
            .addCategory(android.content.Intent.CATEGORY_LAUNCHER)
        val list = pm.queryIntentActivities(mainIntent, 0)
            .mapNotNull { ri ->
                try {
                    (ri.activityInfo.packageName to ri.loadLabel(pm).toString())
                } catch (e: Exception) { null }
            }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
        apps = list
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.85f),
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 6.dp
        ) {
            Column {
                TopAppBar(
                    title = { Text(Strings.t(Strings.allowedAppsLabel)) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, Strings.t(Strings.close))
                        }
                    }
                )
                Text(
                    Strings.t(Strings.allowedAppsHint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    placeholder = { Text(Strings.t(Strings.filterByName)) },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
                val q = query.trim().lowercase()
                val visible = if (q.isEmpty()) apps
                else apps.filter { it.second.lowercase().contains(q) || it.first.lowercase().contains(q) }
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(visible) { (pkg, label) ->
                        ListItem(
                            headlineContent = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            supportingContent = { Text(pkg, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            trailingContent = {
                                IconButton(onClick = {
                                    AppSettings.toggleAllowedApp(pkg)
                                    allowed = AppSettings.allowedAppList()
                                }, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        if (allowed.contains(pkg)) Icons.Default.Star else Icons.Default.StarBorder,
                                        if (allowed.contains(pkg)) Strings.t(Strings.favorite)
                                        else Strings.t(Strings.unfavorite),
                                        tint = if (allowed.contains(pkg)) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            },
                            modifier = Modifier.clickable {
                                AppSettings.toggleAllowedApp(pkg)
                                allowed = AppSettings.allowedAppList()
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Memories manager (Tools tab): list every memory by kind, create by hand,
 * edit, delete. The model's saves carry source=model; user-made edits are
 * source=user. Skills accept a trigger.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MemoriesDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var items by remember { mutableStateOf(emptyList<com.taboia872.androidassist.memory.Memory>()) }
    var editing by remember { mutableStateOf<com.taboia872.androidassist.memory.Memory?>(null) }
    var editKind by remember { mutableStateOf("fact") }
    var editText by remember { mutableStateOf("") }
    var editTrigger by remember { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }
    // Filter & sort (user request): kind filter chips + date/name sort
    var filterKind by remember { mutableStateOf("") }   // "" = all
    var sortMode by remember { mutableStateOf(0) }      // 0 = newest, 1 = oldest, 2 = A-Z
    val filteredSorted = remember(items, filterKind, sortMode) {
        val f = if (filterKind.isBlank()) items else items.filter { it.kind == filterKind }
        when (sortMode) {
            1 -> f.sortedBy { it.created }
            2 -> f.sortedBy { it.text.lowercase() }
            else -> f.sortedByDescending { it.created }
        }
    }

    fun refresh() {
        items = com.taboia872.androidassist.memory.MemoryStore.all(context)
    }
    LaunchedEffect(Unit) { refresh() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.85f),
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 6.dp
        ) {
            Column {
                TopAppBar(
                    title = { Text(Strings.t(Strings.memoriesLabel)) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, Strings.t(Strings.close))
                        }
                    },
                    actions = {
                        TextButton(onClick = {
                            adding = true
                            editing = null
                            editKind = "fact"
                            editText = ""
                            editTrigger = ""
                        }) { Text(Strings.t(Strings.addMemory)) }
                    }
                )
                Text(
                    Strings.t(Strings.memoriesHint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )

                // Filter chips (all/core/preference/fact/skill) + sort toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = filterKind.isBlank(),
                        onClick = { filterKind = "" },
                        label = { Text(Strings.t(Strings.all)) }
                    )
                    listOf("core", "preference", "fact", "skill").forEach { k ->
                        FilterChip(
                            selected = filterKind == k,
                            onClick = { filterKind = k },
                            label = { Text(k) }
                        )
                    }
                    // Sort: newest -> oldest -> A-Z (cycles)
                    FilterChip(
                        selected = false,
                        onClick = { sortMode = (sortMode + 1) % 3 },
                        label = {
                            Text(
                                when (sortMode) {
                                    1 -> Strings.t(Strings.sortOldest)
                                    2 -> Strings.t(Strings.sortByName)
                                    else -> Strings.t(Strings.sortNewest)
                                }
                            )
                        }
                    )
                }

                if (adding || editing != null) {
                    // editor
                    Column(modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("core", "preference", "fact", "skill").forEach { k ->
                                FilterChip(
                                    selected = editKind == k,
                                    onClick = { editKind = k },
                                    label = { Text(k) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = editText,
                            onValueChange = { editText = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(Strings.t(Strings.memoryText)) },
                            minLines = 2
                        )
                        if (editKind == "skill") {
                            OutlinedTextField(
                                value = editTrigger,
                                onValueChange = { editTrigger = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(Strings.t(Strings.memoryTrigger)) },
                                singleLine = true
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                if (editText.isNotBlank()) {
                                    val e = editing
                                    if (e != null) {
                                        MemoryStore.update(context, e.id, editText)
                                        if (e.kind != editKind || e.trigger != editTrigger) {
                                            MemoryStore.delete(context, e.id)
                                            MemoryStore.add(context, editKind, editText, source = "user")
                                        }
                                    } else {
                                        MemoryStore.add(context, editKind, editText, source = "user")
                                    }
                                    adding = false
                                    editing = null
                                    refresh()
                                }
                            }) { Text(Strings.t(Strings.save)) }
                            TextButton(onClick = { adding = false; editing = null }) {
                                Text(Strings.t(Strings.cancel))
                            }
                        }
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        if (filteredSorted.isEmpty()) {
                            item {
                                Text(
                                    if (items.isEmpty()) Strings.t(Strings.noMemories)
                                    else Strings.t(Strings.noMemoriesFiltered),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                        items(filteredSorted) { m ->
                            ListItem(
                                headlineContent = {
                                    Text(m.text, style = MaterialTheme.typography.bodyMedium)
                                },
                                supportingContent = {
                                    Text(
                                        m.kind + (if (m.trigger.isNotBlank()) " \u00b7 " + m.trigger else "") +
                                            " \u00b7 " + m.source,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                },
                                trailingContent = {
                                    Row {
                                        IconButton(onClick = {
                                            editing = m
                                            editKind = m.kind
                                            editText = m.text
                                            editTrigger = m.trigger
                                        }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Default.Edit, Strings.t(Strings.rename),
                                                modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(onClick = {
                                            MemoryStore.delete(context, m.id)
                                            refresh()
                                        }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Default.Delete, Strings.t(Strings.delete),
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Restore a backup of [kind] into the app, showing the result to the user.
 *
 * Shared by the SAF import (a file the user picked) and the workspace
 * import (the backup file read from the app's own folder).
 */
private fun restoreBackupData(context: android.content.Context, kind: String, data: Any) {
    when (kind) {
        BackupStore.KIND_MEMORIES ->
            BackupStore.restoreMemories(context, data as org.json.JSONArray)
        BackupStore.KIND_KEYS ->
            BackupStore.restoreKeys(data as org.json.JSONObject)
        BackupStore.KIND_PERSONAS ->
            BackupStore.restorePersonas(data as org.json.JSONObject)
        // Legacy backup (system prompt only) — still importable.
        BackupStore.KIND_PROMPT ->
            BackupStore.restorePrompt(data as org.json.JSONObject)
        BackupStore.KIND_CHATS ->
            BackupStore.restoreChats(context, data as org.json.JSONArray)
        else -> {
            android.widget.Toast.makeText(
                context, Strings.t(Strings.backupUnknown), android.widget.Toast.LENGTH_LONG
            ).show()
            return
        }
    }
    android.widget.Toast.makeText(
        context, Strings.t(Strings.backupImported), android.widget.Toast.LENGTH_SHORT
    ).show()
}
