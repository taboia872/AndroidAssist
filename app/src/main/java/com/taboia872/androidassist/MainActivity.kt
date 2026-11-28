package com.taboia872.androidassist

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp
import com.taboia872.androidassist.settings.AppSettings
import com.taboia872.androidassist.ui.ChatHistoryScreen
import com.taboia872.androidassist.ui.ChatScreen
import com.taboia872.androidassist.ui.ChatSessions
import com.taboia872.androidassist.ui.PromptInspectorScreen
import com.taboia872.androidassist.ui.SettingsCategory
import com.taboia872.androidassist.ui.SettingsScreen
import com.taboia872.androidassist.ui.TasksScreen
import com.taboia872.androidassist.ui.theme.AndroidAssistTheme
import com.taboia872.androidassist.tts.TtsManager

class MainActivity : ComponentActivity() {
    override fun onResume() {
        super.onResume()
        ChatSessions.appInForeground = true
    }

    override fun onPause() {
        super.onPause()
        ChatSessions.appInForeground = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppSettings.init(this)
        ChatSessions.init(this)
        TtsManager.init(this, AppSettings.config.value.ttsLanguage)
        // Permissions asked once up front (assistant must be hands-free later):
        // notifications (background answers, API 33+), calendar (direct event
        // save), location (get_location tool for transit questions).
        val wanted = buildList {
            if (android.os.Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED
            ) add(android.Manifest.permission.POST_NOTIFICATIONS)
            if (checkSelfPermission(android.Manifest.permission.READ_CALENDAR) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED
            ) add(android.Manifest.permission.READ_CALENDAR)
            if (checkSelfPermission(android.Manifest.permission.WRITE_CALENDAR) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED
            ) add(android.Manifest.permission.WRITE_CALENDAR)
            if (checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED
            ) add(android.Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (wanted.isNotEmpty()) {
            registerForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
            ) { }.launch(wanted.toTypedArray())
        }
        enableEdgeToEdge()
        setContent {
            var screen by remember { mutableStateOf("chat") }
            // The Settings tab is owned HERE (not inside the Settings
            // screen): the trip to the prompt inspector / the task list and
            // back must land on the same tab the user came from.
            var settingsCategory by remember {
                mutableStateOf(SettingsCategory.AI)
            }
            // Which Settings item the user opened the sub-screen from, so
            // coming BACK scrolls to that exact place.
            var settingsAnchor by remember { mutableStateOf<String?>(null) }
            // A notification of a finished task opens its conversation.
            var resumeChatId by remember {
                mutableStateOf(
                    intent?.getStringExtra(
                        com.taboia872.androidassist.tasks.TaskRunnerService.EXTRA_OPEN_CHAT
                    )
                )
            }
            // Swipe direction on the chat: dragging RIGHT->LEFT opens the
            // Settings (the panel then slides in FROM THE RIGHT, dragging
            // the chat to the left with it — like pulling one screen over
            // the other). Dragging LEFT->RIGHT closes it again.
            AndroidAssistTheme {
                // Android back returns to the CHAT instead of exiting the app
                // (user report): only exit from the chat screen itself.
                // The SUB-screens of the Settings (the prompt inspector and
                // the task list) go back to the Settings — not to the chat
                // (user report: they always landed on the chat).
                BackHandler(enabled = screen != "chat") {
                    screen = when (screen) {
                        "prompt_inspector", "tasks" -> "settings"
                        else -> "chat"
                    }
                }

                val chatSwipeModifier = Modifier
                    .fillMaxSize()
                    .pointerInput(screen) {
                        // Horizontal-first detection: only claim the gesture
                        // when it is CLEARLY horizontal, so the vertical
                        // scroll of the chat list is never hijacked.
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
                            if (horizontal && screen == "chat" && dx < -90.dp.toPx()) {
                                // RIGHT -> LEFT opens Settings.
                                screen = "settings"
                            }
                        }
                    }

                // Screen transitions: the Settings panel FOLLOWS THE FINGER.
                // Swipe right->left pulls the panel IN FROM THE RIGHT (the
                // chat is pushed to the left with it); closing pushes the
                // panel back out to the right and the chat returns from the
                // left. (User report: the old direction felt inverted.)
                AnimatedContent(
                    targetState = screen,
                    transitionSpec = {
                        if (targetState == "settings") {
                            // open: settings enter from the RIGHT moving
                            // left; the chat is pushed a quarter to the LEFT
                            slideInHorizontally(tween(280)) { it } togetherWith
                                slideOutHorizontally(tween(280)) { -it / 4 }
                        } else {
                            // close: settings return to the RIGHT edge;
                            // the chat comes back from the left
                            slideInHorizontally(tween(280)) { -it / 4 } togetherWith
                                slideOutHorizontally(tween(280)) { it }
                        }
                    },
                    label = "screens"
                ) { currentScreen ->
                    Box(modifier = if (currentScreen == "chat") chatSwipeModifier else Modifier.fillMaxSize()) {
                        when (currentScreen) {
                            "settings" -> SettingsScreen(
                                onBack = { screen = "chat" },
                                onOpenTasks = {
                                    settingsAnchor = "tasks"
                                    screen = "tasks"
                                },
                                onOpenPromptInspector = {
                                    settingsAnchor = "prompt_inspector"
                                    screen = "prompt_inspector"
                                },
                                initialCategory = settingsCategory,
                                onCategorySelected = { settingsCategory = it },
                                scrollToAnchor = settingsAnchor
                            )
                            "prompt_inspector" -> PromptInspectorScreen(
                                onBack = { screen = "settings" }
                            )
                            // The task list is a SUB-screen of the Settings:
                            // the arrow goes back to them, not to the chat.
                            "tasks" -> TasksScreen(onBack = { screen = "settings" })
                            "history" -> ChatHistoryScreen(
                                onChatSelected = { chatId ->
                                    resumeChatId = chatId
                                    screen = "chat"
                                    // Consume after load: returning from Settings
                                    // later must NOT reload this old chat over
                                    // the current one (the resume-chat bug).
                                },
                                onBack = { screen = "chat" }
                            )
                            else -> ChatScreen(
                                resumeChatId = resumeChatId,
                                onConsumeResumeId = { resumeChatId = null },
                                onOpenSettings = { screen = "settings" },
                                onOpenHistory = { screen = "history" }
                            )
                        }
                    }
                }
            }
        }
    }
}
