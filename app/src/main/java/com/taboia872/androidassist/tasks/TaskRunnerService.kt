package com.taboia872.androidassist.tasks

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import com.taboia872.androidassist.MainActivity
import com.taboia872.androidassist.llm.LocalServer
import com.taboia872.androidassist.llm.LlmProviders
import com.taboia872.androidassist.settings.AppSettings
import com.taboia872.androidassist.ui.ChatSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Runs a scheduled task in the FOREGROUND.
 *
 * The turn happens with the app closed: the service keeps the process
 * alive while the model answers, the result is saved as a Markdown file
 * in the pointed folder and a notification points to the conversation.
 */
class TaskRunnerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val taskId = intent?.getStringExtra(TaskScheduler.EXTRA_TASK_ID) ?: ""
        // The app can be started by the alarm with NO activity: the
        // settings (the encrypted preferences) have to be loaded here,
        // otherwise the model comes back empty and the personas throw.
        try {
            AppSettings.init(applicationContext)
        } catch (e: Exception) {
        }
        startForegroundCompat("Executando a tarefa…")
        scope.launch {
            var error: String? = null
            try {
                runTask(taskId)
            } catch (e: Exception) {
                error = e.message ?: e.javaClass.simpleName
            }
            // A failed task MUST say so (a silent failure is worse).
            if (error != null) {
                notifyFailure(taskId, error)
            }
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    /** The turn of the task + the result (file + notification). */
    private suspend fun runTask(taskId: String) {
        val app = applicationContext
        val task = TaskStore.byId(app, taskId) ?: return
        val session = ChatSession(app)
        // One conversation per task: the notification reopens it.
        session.chatId = task.chatId()
        // The session would post its own "the model answered" notification:
        // the task has its own, with the result.
        session.suppressBackgroundNotification = true
        // The TASK decides if the answer is spoken (its own switch).
        session.suppressTts = true
        // The PERSONA of the task (its prompt, its model, its provider)
        // — or the app's current settings when the task has none.
        val cfg = AppSettings.config.value
        val persona = task.personaId.takeIf { it.isNotBlank() }
            ?.let { id -> AppSettings.personas().firstOrNull { it.id == id } }
        val base = cfg.copy(
            systemPrompt = persona?.systemPrompt ?: cfg.systemPrompt,
            providerId = persona?.providerId ?: cfg.providerId,
            baseUrl = persona?.baseUrl ?: cfg.baseUrl,
            model = persona?.model ?: cfg.model,
            webSearchEnabled = persona?.webSearchEnabled ?: cfg.webSearchEnabled,
            searchEngine = persona?.searchEngine ?: cfg.searchEngine,
            ttsEnabled = persona?.ttsEnabled ?: cfg.ttsEnabled,
            ttsMethod = persona?.ttsMethod ?: cfg.ttsMethod,
            ttsLanguage = persona?.ttsLanguage ?: cfg.ttsLanguage,
            fishModel = persona?.fishModel ?: cfg.fishModel,
            fishVoiceId = persona?.fishVoiceId ?: cfg.fishVoiceId,
            fishVoiceName = persona?.fishVoiceName ?: cfg.fishVoiceName
        )
        // The local server down? The task runs with the CLOUD model
        // (the user asked for this fallback).
        val override = if (base.providerId == LlmProviders.LOCAL.id &&
            !LocalServer.isUp(base.baseUrl)
        ) {
            cloudFallback(base)
        } else base
        // The pre-prompt tells the model this is an automatic run (the
        // answer goes to a notification, not to a live conversation).
        val context = task.contextPrompt.ifBlank {
            com.taboia872.androidassist.i18n.Strings.t(
                com.taboia872.androidassist.i18n.Strings.taskDefaultContext
            )
        }
        // The language instruction is appended by the APP, in the language
        // of the app: the task has no user message, so the model has no
        // "user's language" to follow and falls back to the system prompt
        // (English) — the answer came out in English even with the
        // instructions written in Portuguese (user report).
        val languageRule = com.taboia872.androidassist.i18n.Strings.t(
            com.taboia872.androidassist.i18n.Strings.taskAnswerLanguage
        )
        val fullPrompt = if (context.isBlank()) {
            languageRule + "\n\n" + task.prompt
        } else {
            context + "\n\n" + languageRule + "\n\n" + task.prompt
        }
        session.send(
            fullPrompt,
            allowedTools = task.allowedTools,
            cfgOverride = override
        )
        // The session runs the turn in its own scope: wait for it to end.
        var waited = 0
        while (session.busy && waited < MAX_TURN_MS) {
            delay(150)
            waited += 150
        }
        val answer = lastAnswerText(session)
        // The task can SPEAK the answer (the user chose it at creation).
        if (task.speak && answer.isNotBlank()) {
            speakAnswer(base, answer)
        }
        TaskStore.upsert(
            app,
            task.copy(
                lastRunAt = System.currentTimeMillis(),
                lastResult = answer.replace(Regex("\\s+"), " ").trim().take(160)
            )
        )
        // Arm the next run (the "once" mode has none).
        TaskScheduler.schedule(app, task)
        notifyResult(app, task, answer)
    }

    /**
     * The cloud configuration to use when the local server is down: the
     * first cloud provider with a key and the last model used with one.
     */
    private fun cloudFallback(
        cfg: com.taboia872.androidassist.settings.AppConfig
    ): com.taboia872.androidassist.settings.AppConfig? {
        if (cfg.lastCloudModel.isBlank()) return null
        val provider = LlmProviders.ALL.firstOrNull { p ->
            p.id != LlmProviders.LOCAL.id &&
                p.id != "custom" &&
                p.defaultBaseUrl.isNotBlank() &&
                AppSettings.keysFor(p.id).isNotEmpty()
        } ?: return null
        return cfg.copy(
            providerId = provider.id,
            baseUrl = provider.defaultBaseUrl,
            model = cfg.lastCloudModel
        )
    }

    /**
     * Speaks the answer with the TTS engine (the same one the chat
     * uses): the persona's voice when the task has a persona.
     *
     * When the voice server FAILS, the app says a GENERIC sentence instead
     * of reading the error message (the user asked for it): the raw error
     * ("FishAudio HTTP 401…") is noise for a listener, and the result is
     * still in the notification. The fallback uses the SYSTEM engine, which
     * does not depend on the server that just failed.
     */
    private suspend fun speakAnswer(
        cfg: com.taboia872.androidassist.settings.AppConfig,
        text: String
    ) {
        val spoken = text.replace(Regex("[*#`_~]"), "").trim()
        if (spoken.isBlank()) return
        val ok = try {
            when (cfg.ttsMethod) {
                "fish" -> com.taboia872.androidassist.tts.FishTts.speak(spoken)
                else -> {
                    com.taboia872.androidassist.tts.TtsManager.applyLanguage(cfg.ttsLanguage)
                    com.taboia872.androidassist.tts.TtsManager.speak(spoken)
                }
            }
        } catch (e: Exception) {
            false
        }
        if (ok) return
        // The voice server failed: say the generic sentence (system voice).
        try {
            com.taboia872.androidassist.tts.TtsManager.applyLanguage(cfg.ttsLanguage)
            com.taboia872.androidassist.tts.TtsManager.speak(
                com.taboia872.androidassist.i18n.Strings.t(
                    com.taboia872.androidassist.i18n.Strings.taskSpeakFailed
                )
            )
        } catch (e: Exception) {
        }
    }

    /** The text of the last answer of the session. */
    private fun lastAnswerText(session: ChatSession): String {
        val last = session.messages.lastOrNull { it.role == "assistant" } ?: return ""
        return last.blocks
            .filter { it.kind == "answer" }
            .map { it.text }
            .joinToString("\n\n")
            .trim()
    }


    // ------------------------------------------------------- notifications

    private fun startForegroundCompat(text: String) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_RUN, "Tarefas agendadas", NotificationManager.IMPORTANCE_LOW
                )
            )
        }
        val n = builder(CHANNEL_RUN, "AndroidAssist", text).build()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_RUN, n,
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIFICATION_RUN, n)
            }
        } catch (e: Exception) {
        }
    }

    /** The "task finished" notification: the tap reopens the chat. */
    private fun notifyResult(context: Context, task: ScheduledTask, answer: String) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_RESULT, "Resultado das tarefas",
                    NotificationManager.IMPORTANCE_HIGH
                )
            )
        }
        val preview = answer.replace(Regex("\\s+"), " ").trim().take(160)
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_OPEN_CHAT, task.chatId())
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pending = PendingIntent.getActivity(
            context, task.id.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = builder(CHANNEL_RESULT, task.title.ifBlank { "Tarefa concluída" }, preview)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        try {
            manager.notify(NOTIFICATION_RESULT + (task.id.hashCode() and 0x0FFF), n)
        } catch (e: SecurityException) {
        }
    }

    /** The notification of a task that FAILED (it says what happened). */
    private fun notifyFailure(taskId: String, error: String) {
        val app = applicationContext
        val task = TaskStore.byId(app, taskId)
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_RESULT, "Resultado das tarefas",
                    NotificationManager.IMPORTANCE_HIGH
                )
            )
        }
        val n = builder(CHANNEL_RESULT, task?.title ?: "Tarefa", error.take(160))
            .setAutoCancel(true)
            .build()
        try {
            manager.notify(
                NOTIFICATION_RESULT + (taskId.hashCode() and 0x0FFF), n
            )
        } catch (e: SecurityException) {
        }
    }

    private fun builder(channelId: String, title: String, text: String): Notification.Builder {
        val b = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return b.setSmallIcon(android.R.drawable.ic_menu_send)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
    }

    companion object {
        /** The intent extra that opens a conversation. */
        const val EXTRA_OPEN_CHAT = "open_chat_id"
        private const val CHANNEL_RUN = "task_runs"
        private const val CHANNEL_RESULT = "task_results"
        private const val NOTIFICATION_RUN = 2001
        private const val NOTIFICATION_RESULT = 2002
        private const val MAX_TURN_MS = 20 * 60 * 1000

        /** Start the service that runs the task. */
        fun start(context: Context, taskId: String) {
            val intent = Intent(context, TaskRunnerService::class.java).apply {
                putExtra(TaskScheduler.EXTRA_TASK_ID, taskId)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                // Android 12+ blocks a foreground service started from the
                // background without the exact-alarm exemption.
            }
        }
    }
}
