package com.taboia872.androidassist.tasks

import com.taboia872.androidassist.i18n.Strings
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

/**
 * A task the assistant runs BY ITSELF, on a schedule.
 *
 * The user creates it with a prompt, a time and the list of tools it
 * may use; the app wakes up, runs the turn and saves the result as a
 * file (plus a notification).
 */
data class ScheduledTask(
    val id: String = UUID.randomUUID().toString(),
    /** Short name (shown in the list). */
    val title: String,
    /** What the assistant should do. */
    val prompt: String,
    /**
     * The tools the task MAY use: the ability ids (alarm, timer,
     * calendar, location, files, open_url) + "web_search" + "memory".
     * Empty = no tools at all (the model only writes the report).
     */
    val allowedTools: List<String> = emptyList(),
    /**
     * "daily" | "weekly" | "once" | "interval".
     *
     * "interval" = repeat every [intervalMinutes] minutes WITHIN the
     * same day, between [windowStartMin] and [windowEndMin] (minutes
     * from midnight). It is the mode that lets a task run several times
     * a day without firing in the middle of the night.
     */
    val repeatMode: String = REPEAT_DAILY,
    /** For "interval": every N minutes (15..1440). */
    val intervalMinutes: Int = 60,
    /**
     * For "interval": the window of the day when the task MAY fire,
     * in minutes from midnight. Outside it, the task waits for the
     * next window (it never fires at 3am if the window is 08:00-22:00).
     */
    val windowStartMin: Int = 8 * 60,
    val windowEndMin: Int = 22 * 60,
    val hour: Int = 7,
    val minute: Int = 0,
    /** For "weekly": the days (Calendar.DAY_OF_WEEK: 1=Mon .. 7=Sun). */
    val daysOfWeek: List<Int> = emptyList(),
    /** For "once": the exact moment (epoch millis). */
    val onceAt: Long = 0L,
    /**
     * The persona the task uses (its prompt, its model, its provider).
     * Empty = the app's current settings.
     */
    val personaId: String = "",
    /**
     * The instructions the model reads BEFORE the task itself (the
     * default tells it the answer is automatic, not a live chat).
     */
    val contextPrompt: String = "",
    /** The task speaks the answer out loud (the TTS engine). */
    val speak: Boolean = false,
    val enabled: Boolean = true,
    /** When it last ran (epoch millis). */
    val lastRunAt: Long = 0L,
    /** A one-line preview of the last result. */
    val lastResult: String = ""
) {

    /**
     * The next moment this task should run (0 = never).
     *
     * The "weekly" mode walks the next 8 days looking for a day in the
     * list (the day of the week is Calendar.DAY_OF_WEEK: Sunday = 1).
     */
    fun nextRunAt(from: Long = System.currentTimeMillis()): Long {
        when (repeatMode) {
            REPEAT_ONCE -> return if (onceAt > from) onceAt else 0L
            REPEAT_INTERVAL -> {
                // Every N minutes, inside the day's window. The next run
                // is the next slot AFTER "from" that still falls inside
                // the window; when the window is over for today, it is
                // the first slot of the next day.
                val step = intervalMinutes.coerceIn(15, 1440) * 60_000L
                val start = windowStartMin.coerceIn(0, 1439) * 60_000L
                val end = windowEndMin.coerceIn(1, 1440) * 60_000L
                val dayStart = startOfDay(from)
                // The first slot of the day: the window start.
                var slot = dayStart + start
                // Walk the slots of TODAY (bounded: at most 96 for 15min).
                var guard = 0
                while (slot <= dayStart + end && guard < 200) {
                    if (slot > from) return slot
                    slot += step
                    guard++
                }
                // Nothing left today: the first slot of TOMORROW.
                return slotOfDay(nextDayStart(dayStart), start)
            }
            REPEAT_WEEKLY -> {
                if (daysOfWeek.isEmpty()) return 0L
                for (offset in 0..7) {
                    val probe = Calendar.getInstance()
                    probe.timeInMillis = from
                    probe.add(Calendar.DAY_OF_YEAR, offset)
                    probe.set(Calendar.HOUR_OF_DAY, hour)
                    probe.set(Calendar.MINUTE, minute)
                    probe.set(Calendar.SECOND, 0)
                    probe.set(Calendar.MILLISECOND, 0)
                    if (probe.get(Calendar.DAY_OF_WEEK) in daysOfWeek &&
                        probe.timeInMillis > from
                    ) return probe.timeInMillis
                }
                return 0L
            }
            else -> {
                val cal = Calendar.getInstance()
                cal.timeInMillis = from
                cal.set(Calendar.HOUR_OF_DAY, hour)
                cal.set(Calendar.MINUTE, minute)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                if (cal.timeInMillis <= from) cal.add(Calendar.DAY_OF_YEAR, 1)
                return cal.timeInMillis
            }
        }
    }

    /** A human label of the schedule. */
    fun scheduleLabel(): String = when (repeatMode) {
        REPEAT_ONCE -> "Uma vez"
        REPEAT_WEEKLY -> "Semanal"
        REPEAT_INTERVAL -> "A cada ${intervalMinutes.coerceIn(15, 1440)} min"
        else -> "Diário"
    }

    /** The window of the day when the task may fire ("08:00 - 22:00"). */
    fun windowLabel(): String =
        String.format("%02d:%02d - %02d:%02d",
            windowStartMin.coerceIn(0, 1439) / 60,
            windowStartMin.coerceIn(0, 1439) % 60,
            windowEndMin.coerceIn(1, 1440) / 60,
            (windowEndMin.coerceIn(1, 1440) % 60))

    /** The time as "07:00". */
    fun timeLabel(): String =
        String.format("%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    /** The chat id of the task's conversation (one chat per task). */
    fun chatId(): String = "task-$id"

    /** The midnight of the day the given moment belongs to. */
    private fun startOfDay(millis: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    /** The given minute-of-day of the given day. */
    private fun slotOfDay(dayStart: Long, minuteOfDay: Long): Long =
        dayStart + minuteOfDay * 60_000L

    /** The midnight of the NEXT day (DST-safe: Calendar, not +24h). */
    private fun nextDayStart(dayStart: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = dayStart
        cal.add(Calendar.DAY_OF_YEAR, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("prompt", prompt)
        put("allowedTools", JSONArray(allowedTools))
        put("repeatMode", repeatMode)
        put("intervalMinutes", intervalMinutes)
        put("windowStartMin", windowStartMin)
        put("windowEndMin", windowEndMin)
        put("hour", hour)
        put("minute", minute)
        put("daysOfWeek", JSONArray(daysOfWeek))
        put("onceAt", onceAt)
        put("personaId", personaId)
        put("contextPrompt", contextPrompt)
        put("speak", speak)
        put("enabled", enabled)
        put("lastRunAt", lastRunAt)
        put("lastResult", lastResult)
    }

    companion object {
        /**
         * The OLD default pre-prompt (hardcoded in English in the app
         * before the default moved to the i18n). A task saved with it
         * follows the app's CURRENT language instead of the frozen text.
         */
        const val OLD_DEFAULT_CONTEXT =
            "This is an AUTOMATIC scheduled task: the app woke up and ran " +
                "this request by itself at the scheduled time (nobody is typing " +
                "right now). Your answer will be shown in a notification, saved " +
                "in the chat history and may be read out loud. Answer as if the " +
                "user had asked it right now: complete, self-contained and " +
                "practical, without asking for confirmation."

        /**
         * The default pre-prompt in the app's CURRENT language.
         *
         * The model has to know the answer is an automatic execution (no
         * one is typing) and that it may end up in a notification and in
         * the chat history.
         */
        fun defaultContext(): String = Strings.t(Strings.taskDefaultContext)

        /**
         * True when the stored pre-prompt is a DEFAULT (not a text the
         * user wrote): blank, the old English one, or the current default
         * in any language the app ships. Such a task follows the app's
         * current language instead of a frozen text.
         */
        fun isDefaultContext(stored: String): Boolean =
            stored.isBlank() ||
                stored == OLD_DEFAULT_CONTEXT ||
                Strings.taskDefaultContextVariants().contains(stored)

        const val REPEAT_DAILY = "daily"
        const val REPEAT_WEEKLY = "weekly"
        const val REPEAT_ONCE = "once"
        /** Repeat every N minutes inside the day's window. */
        const val REPEAT_INTERVAL = "interval"

        fun fromJson(o: JSONObject): ScheduledTask? {
            val id = o.optString("id").ifBlank { return null }
            return ScheduledTask(
                id = id,
                title = o.optString("title"),
                prompt = o.optString("prompt"),
                allowedTools = o.optJSONArray("allowedTools").toStringList(),
                repeatMode = o.optString("repeatMode", REPEAT_DAILY),
                intervalMinutes = o.optInt("intervalMinutes", 60),
                windowStartMin = o.optInt("windowStartMin", 8 * 60),
                windowEndMin = o.optInt("windowEndMin", 22 * 60),
                hour = o.optInt("hour", 7),
                minute = o.optInt("minute", 0),
                daysOfWeek = o.optJSONArray("daysOfWeek").toIntList(),
                onceAt = o.optLong("onceAt", 0L),
                personaId = o.optString("personaId", ""),
                contextPrompt = o.optString("contextPrompt", ""),
                speak = o.optBoolean("speak", false),
                enabled = o.optBoolean("enabled", true),
                lastRunAt = o.optLong("lastRunAt", 0L),
                lastResult = o.optString("lastResult")
            )
        }
    }
}

/** JSONArray -> List<String> (the malformed entries are ignored). */
private fun JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    val out = mutableListOf<String>()
    for (i in 0 until length()) {
        optString(i).takeIf { it.isNotBlank() }?.let { out.add(it) }
    }
    return out
}

/** JSONArray -> List<Int> (only the positive values). */
private fun JSONArray?.toIntList(): List<Int> {
    if (this == null) return emptyList()
    val out = mutableListOf<Int>()
    for (i in 0 until length()) {
        val v = optInt(i, -1)
        if (v > 0) out.add(v)
    }
    return out
}
