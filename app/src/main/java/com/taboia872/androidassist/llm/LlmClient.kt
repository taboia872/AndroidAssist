package com.taboia872.androidassist.llm

import com.taboia872.androidassist.net.Net
import com.taboia872.androidassist.settings.AppSettings
import com.taboia872.androidassist.tools.ToolAbility
import com.taboia872.androidassist.tools.ToolCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.io.InputStreamReader

/**
 * One completed tool exchange to replay in the next request: the assistant's
 * tool_call (with any partial answer it produced before calling) and the
 * tool result. Multiple exchanges = the model searched more than once.
 */
data class ToolExchange(
    val callId: String,
    val callName: String,
    val assistantContent: String,
    val result: String,
    /**
     * The arguments the model passed, as the raw JSON string it sent.
     *
     * CRITICAL: replaying the call with `arguments = "{}"` hides the
     * parameters from the model — it then looks like the tool was called
     * with no arguments, and the model calls it AGAIN (the "tool spam").
     */
    val argsJson: String = "{}"
)

sealed class StreamEvent {
    data class Content(val text: String) : StreamEvent()
    data class Reasoning(val text: String) : StreamEvent()
    /** Model requests a tool; carries the raw arguments JSON. */
    data class ToolCall(val id: String, val name: String, val args: String) : StreamEvent()
    data class Error(val message: String) : StreamEvent()
}

/**
 * Minimal, provider-agnostic OpenAI-compatible client. Reads endpoint, key
 * and model from AppSettings at call time — switching providers in Settings
 * takes effect on the very next message, no restart, no service reload.
 * Model listing lives in ModelCatalog (rich metadata), not here.
 *
 * Messages: triples of (role, content, imageBase64?). Images go out as the
 * OpenAI vision multipart content shape; plain text stays a simple string.
 */
object LlmClient {

    /**
     * The connection of the stream being read RIGHT NOW. stop() disconnects
     * it so a blocked read() aborts immediately — without this the local
     * server keeps generating after the user pressed STOP (llama.cpp report).
     */
    @Volatile private var activeConn: HttpURLConnection? = null

    /** Kill the in-flight stream (called by ChatSession.stop()). */
    fun abortActive() {
        try {
            activeConn?.disconnect()
        } catch (e: Exception) {
        }
        activeConn = null
    }

    // ----------------------------------------------------------- tools

    /** Simple tool spec builder. */
    /**
     * Is this a LOCAL endpoint (the llama.cpp server on the phone or on
     * the LAN)? The local model needs a much longer read timeout.
     */
    private fun isLocalEndpoint(baseUrl: String): Boolean {
        val u = baseUrl.lowercase()
        return u.contains("127.0.0.1") || u.contains("localhost") || u.contains("0.0.0.0")
    }

    private fun tool(
        name: String,
        description: String,
        properties: Pair<String, String>, // (paramName, description)
        required: List<String> = emptyList(),
        extraProps: Map<String, Pair<String, String>> = emptyMap() // param -> (type, desc)
    ): JSONObject = JSONObject().apply {
        put("type", "function")
        put("function", JSONObject().apply {
            put("name", name)
            // The SLIM mode: one line per tool. The ablation of tool
            // documentation shows the long prose is redundant (the name
            // already states the purpose) while the PARAMETER
            // descriptions carry the accuracy — those stay untouched.
            put(
                "description",
                if (AppSettings.config.value.slimPrompt) {
                    SHORT_PURPOSE[name] ?: description
                } else {
                    description
                }
            )
            put("parameters", JSONObject().apply {
                put("type", "object")
                put("properties", JSONObject().apply {
                    put(properties.first, JSONObject().apply {
                        put("type", "string")
                        put("description", properties.second)
                    })
                    extraProps.forEach { (param, typeDesc) ->
                        put(param, JSONObject().apply {
                            put("type", typeDesc.first)
                            put("description", typeDesc.second)
                        })
                    }
                })
                if (required.isNotEmpty()) put("required", org.json.JSONArray(required))
            })
        })
    }

    /**
     * Device tool specs (Tier 1+2): local actions executed on the phone via
     * Android Intents. Declared whenever deviceToolsEnabled is on.
     *
     * Each spec carries the ABILITY it belongs to, so the user can switch
     * them ONE BY ONE (alarm without location, clipboard without map...).
     */
    private fun deviceToolSpecs(): List<Pair<String, JSONObject>> = listOf(
        ToolAbility.ALARM to tool(
            "set_alarm",
            "Set an alarm on the user's phone. Use for wake-up alarms and reminders at a specific TIME of day.",
            "label" to "Short alarm label/message",
            required = listOf("label"),
            extraProps = mapOf(
                "hour" to ("integer" to "Hour 0-23 (24h format)"),
                "minute" to ("integer" to "Minute 0-59"),
                "days" to ("array" to "Repeat days as strings: mon,tue,wed,thu,fri,sat,sun. Empty = one-time alarm")
            )
        ),
        ToolAbility.TIMER to tool(
            "set_timer",
            "Start a countdown timer on the user's phone (e.g. 'remind me in 10 minutes', '5 minute egg timer').",
            "label" to "Short timer label",
            extraProps = mapOf(
                "seconds" to ("integer" to "Total duration in seconds")
            )
        ),
        ToolAbility.CALENDAR to tool(
            "add_calendar_event",
            "Open a new calendar event pre-filled on the user's calendar app. The user reviews and saves it there.",
            "title" to "Event title",
            required = listOf("title"),
            extraProps = mapOf(
                "begin_time" to ("string" to "Start time ISO 8601 local, e.g. 2026-10-22T15:30 (resolve relative dates like 'tomorrow 10am' to a real date first)"),
                "duration_minutes" to ("integer" to "Event duration in minutes (default 60)"),
                "all_day" to ("boolean" to "True for an all-day event"),
                "description" to ("string" to "Optional event description/location")
            )
        ),
        ToolAbility.LOCATION to tool(
            "get_location",
            "Get the user's approximate current location (latitude/longitude, ~city block accuracy). Use it for local questions: transit (bus/metro stops and schedules), nearby places, weather. Coordinates are approximate and stay private.",
            "_" to "No parameters needed"
        ),
        ToolAbility.FILES to tool(
            "write_file",
            "Create or replace a TEXT file in the user's workspace folder (the folder they pointed at in Settings). Use it to save a report, a summary, a list or any text the user asks to keep.",
            "filename" to "File name with extension, e.g. notes.txt or resumo-2026-11-16.md",
            required = listOf("filename"),
            extraProps = mapOf(
                "content" to ("string" to "The full text to write into the file"),
                "folder" to ("string" to "Optional subfolder of the workspace to write into, e.g. Notes. Leave empty for the workspace root.")
            )
        ),
        ToolAbility.FILES to tool(
            "read_file",
            "Read a text file from the user's workspace folder. Use it before editing a file so you know its current content.",
            "filename" to "File name with extension, e.g. notes.txt",
            required = listOf("filename"),
            extraProps = mapOf(
                "folder" to ("string" to "Optional subfolder of the workspace to read from, e.g. Notes. Leave empty for the workspace root.")
            )
        ),
        ToolAbility.FILES to tool(
            "list_files",
            "List what is inside a folder of the user's workspace: the files AND the subfolders. Use it to discover what is there before reading or writing.",
            "folder" to "Optional subfolder to list, e.g. Notes. Leave empty to list the workspace root.",
            required = emptyList()
        ),
        ToolAbility.FILES to tool(
            "create_folder",
            "Create a FOLDER (subdirectory) inside the user's workspace folder. Use it when the user asks to organize files into a folder.",
            "name" to "Name of the new folder, e.g. Notas or Relatorios",
            required = listOf("name"),
            extraProps = mapOf(
                "folder" to ("string" to "Optional subfolder to create it inside. Leave empty to create it in the workspace root.")
            )
        ),
        ToolAbility.FILES to tool(
            "delete_file",
            "Delete a FILE from the user's workspace folder. Only use it when the user explicitly asks to delete or remove that file.",
            "filename" to "File name with extension, e.g. old-notes.txt",
            required = listOf("filename"),
            extraProps = mapOf(
                "folder" to ("string" to "Optional subfolder of the workspace to delete from, e.g. Notes. Leave empty for the workspace root.")
            )
        ),
        ToolAbility.FILES to tool(
            "delete_folder",
            "Delete a FOLDER from the user's workspace folder, together with everything inside it. Use it when the user asks to remove a directory or a subfolder.",
            "name" to "Name of the folder to delete, e.g. Notas",
            required = listOf("name"),
            extraProps = mapOf(
                "folder" to ("string" to "Optional subfolder of the workspace that CONTAINS the folder to delete. Leave empty for the workspace root.")
            )
        ),
        ToolAbility.OPEN_URL to tool(
            "open_url",
            "Open a web page on the device, in the browser. Use it when the user asks to open a link, a site, a YouTube video or playlist, or to see one of the results of a web search.",
            "url" to "The full address, starting with http:// or https://",
            required = listOf("url"),
            extraProps = mapOf(
                "title" to ("string" to "Optional label for the link (the title of the page), shown to the user.")
            )
        ),
        ToolAbility.SCHEDULE to tool(
            "schedule_task",
            "Schedule a task for the assistant to run BY ITSELF later (it works with the app closed). " +
                "Use it when the user asks for something to happen at a time or on a schedule " +
                "(a daily report, a reminder, a weekly summary). The task runs exactly as you would " +
                "answer it, and the result opens in its own conversation.",
            "title" to "Short title of the task (shown in the list)",
            required = listOf("title", "prompt", "time"),
            extraProps = mapOf(
                "prompt" to ("string" to "What the assistant must do at that time (a full instruction, in the user's language)"),
                "time" to ("string" to "The time of the day in 24h format, e.g. '17:00'. For repeat=interval this is the START of the window."),
                "date" to ("string" to "The date for a ONE-TIME task, e.g. '2026-11-22'. Leave empty for daily/weekly."),
                "repeat" to ("string" to "once | daily | weekly | interval (default: once when a date is given, daily otherwise). 'interval' repeats every 'every_minutes' minutes inside the 'window_start'-'window_end' window (the task never fires outside it)."),
                "days" to ("array" to "The days of the week for a weekly task: mon,tue,wed,thu,fri,sat,sun"),
                "tools" to ("array" to "The tools that task may use: web_search, alarm, timer, calendar, location, files, open_url. Only the ones the user has enabled are accepted."),
                "persona" to ("string" to "Optional name of the persona (the assistant profile) to use for the task"),
                "context" to ("string" to "Optional instructions the model reads BEFORE the task (e.g. to tell it the answer is automatic and will be read aloud)."),
                "speak" to ("boolean" to "True to read the answer out loud when the task runs"),
                "every_minutes" to ("integer" to "For repeat=interval: how often the task runs, in minutes (15..1440)"),
                "window_start" to ("string" to "For repeat=interval: the time of day the task may start firing, e.g. '08:00'"),
                "window_end" to ("string" to "For repeat=interval: the time of day the task stops firing, e.g. '22:00'")
            )
        ),
        ToolAbility.SCHEDULE to tool(
            "list_tasks",
            "List the scheduled tasks of the assistant (what is scheduled, when it runs next, whether it is enabled). " +
                "Use it when the user asks what is scheduled, or to find the id of a task to cancel.",
            "query" to "Optional filter: a word of the title. Leave empty to list everything."
        ),
        ToolAbility.SCHEDULE to tool(
            "cancel_task",
            "Cancel a scheduled task (it stops running). Use the id from list_tasks.",
            "id" to "The id of the task (from list_tasks). If the id is unknown, the title is used instead.",
            required = listOf("id"),
            extraProps = mapOf(
                "title" to ("string" to "Optional title of the task to cancel")
            )
        ),
    )

    /**
     * The ONE-LINE purpose of each tool — the slim prompt for small
     * models. The name of the tool already says most of it; the long
     * descriptions cost tokens and buy nothing (the ablation of tool
     * documentation: removing them cuts the schema by a third to a half
     * at no detectable cost).
     */
    private val SHORT_PURPOSE: Map<String, String> = mapOf(
        "set_alarm" to "Set an alarm on the phone.",
        "set_timer" to "Start a countdown timer on the phone.",
        "add_calendar_event" to "Open a pre-filled calendar event for the user to review.",
        "get_location" to "Get the user's current location.",
        "write_file" to "Write a text file in the app's workspace.",
        "read_file" to "Read a text file from the workspace.",
        "list_files" to "List the files in a workspace folder.",
        "create_folder" to "Create a folder in the workspace.",
        "delete_file" to "Delete a file from the workspace.",
        "delete_folder" to "Delete a folder from the workspace.",
        "open_url" to "Open a web page in the browser.",
        "web_search" to "Search the web for current information.",
        "save_memory" to "Save a lasting memory about the user.",
        "search_memories" to "Search the user's saved memories.",
        "forget_memory" to "Forget a saved memory.",
        "schedule_task" to "Schedule a task for the assistant to run later.",
        "list_tasks" to "List the scheduled tasks.",
        "cancel_task" to "Cancel a scheduled task.",
        "generate_image" to "Generate an image with the image provider."
    )

    /**
     * The tool specs of a request (the very same ones it sends) + the
     * names. Extracted so the PROMPT INSPECTOR shows exactly what
     * would go out — the specs can never drift apart.
     */
    private fun buildSpecs(
        cfg: com.taboia872.androidassist.settings.AppConfig,
        toolsEnabled: Boolean,
        allowWebSearch: Boolean,
        allowedTools: List<String>?,
        webSearchOverride: Boolean?,
        /**
         * The chat's own switches for the device abilities: an ability set
         * to FALSE is not declared to the model in THIS chat. Missing id =
         * follow the global setting. This only NARROWS the global state —
         * the user can unmark a tool in the chat without changing the
         * Configurations.
         */
        toolOverrides: Map<String, Boolean>? = null
    ): Pair<org.json.JSONArray, List<String>> {
        val specs = org.json.JSONArray()
        val names = mutableListOf<String>()
        if (!toolsEnabled) return Pair(specs, names)
        // Each tool group is INDEPENDENT: turning the web search off
        // must NOT hide the Android abilities, and vice-versa.
        val webAllowed = webSearchOverride
            ?: cfg.webSearchEnabled
        if (allowWebSearch && webAllowed &&
            (allowedTools == null || allowedTools.contains("web_search"))
        ) {
            specs.put(tool(
                "web_search",
                "Search the web for current information (news, prices, weather, " +
                    "recent events). Use when the question needs up-to-date facts.",
                "query" to "The search query, in the user's language",
                required = listOf("query")
            ))
        }
        // Android abilities — ONE BY ONE (the user can switch each).
        deviceToolSpecs().forEach { (ability, spec) ->
            // The global setting gates the whole group; the chat's own
            // override can only turn one OFF (never on, so the chat cannot
            // grant a tool the user disabled in the Configurations).
            val chatAllows = toolOverrides?.get(ability) ?: true
            if (AppSettings.abilityEnabled(ability) && chatAllows &&
                (allowedTools == null || allowedTools.contains(ability))
            ) specs.put(spec)
        }
        // Image generation — its own group: the image provider of the
        // Settings, behind the tool generate_image.
        val imageAllowed = toolOverrides?.get(ToolAbility.IMAGE) ?: true
        if (AppSettings.abilityEnabled(ToolAbility.IMAGE) && imageAllowed &&
            (allowedTools == null || allowedTools.contains(ToolAbility.IMAGE))
        ) specs.put(generateImageSpec())
        // Memory tools — their own group.
        if (ToolCatalog.memoryToolsDeclared(cfg, allowedTools)) {
            memoryToolSpecs().forEach { specs.put(it) }
        }
        for (i in 0 until specs.length()) {
            names += specs.getJSONObject(i)
                .getJSONObject("function").getString("name")
        }
        return Pair(specs, names)
    }

    /**
     * What a request would declare RIGHT NOW (the prompt inspector).
     */
    fun currentToolSpecs(): Pair<org.json.JSONArray, List<String>> = buildSpecs(
        cfg = AppSettings.config.value,
        toolsEnabled = AppSettings.anyToolEnabled(),
        allowWebSearch = true,
        allowedTools = null,
        webSearchOverride = null
    )

    /**
     * The spec of the image generation.
     *
     * The description tells the chat model what the tool is FOR: to write a
     * SELF-CONTAINED prompt for the image model. The user may ask to
     * remove personal data from it, or to improve it, and the chat model is
     * the one that understands the request and translates it.
     */
    private fun generateImageSpec(): JSONObject = tool(
        "generate_image",
        "Generate an image with the image provider of the phone. " +
            "Write the prompt for the image model: it must be SELF-CONTAINED, " +
            "describing only what is visible in the picture (subject, setting, " +
            "style, colors, light, framing). Do NOT copy the conversation into it. " +
            "Leave out any personal or sensitive detail the user did not ask to " +
            "show. If the user asked for a shape, a size or a style, put it in the " +
            "prompt and in the format field.",
        "prompt" to "The self-contained prompt for the image model",
        extraProps = mapOf(
            "format" to ("string" to "The shape asked, as WIDTHxHEIGHT (e.g. 1024x1536). Empty = the default"),
            "model" to ("string" to "The image model to use, when the user asked for a specific one")
        )
    )

    /**
     * Memory tool specs — their OWN group, independent from the Android
     * abilities and from the web search.
     */
    private fun memoryToolSpecs(): List<JSONObject> = listOf(
        tool(
            "save_memory",
            "Save a lasting memory about the user. ONLY for durable information: standing instructions (kind=core: how you must behave with this user), explicit tastes/preferences expressed as SHORT phrases (kind=preference), or stable world facts (kind=fact: numbers, names, schedules, addresses). NEVER save task content, transient state or anything the user asked you to just do once. Check the wording with the user's own phrasing. At most ONE save per turn.",
            "text" to "The memory content, short and self-contained",
            required = listOf("text"),
            extraProps = mapOf(
                "kind" to ("string" to "core | preference | fact — core=standing instruction, preference=short user taste, fact=stable world fact")
            )
        ),
        tool(
            "search_memories",
            "Search the user's saved memories (facts and skills you cannot see in the prompt). ALWAYS call this when the question involves personal facts (bus lines, contacts, schedules, addresses) or when the user mentions doing a routine you may have stored.",
            "query" to "What to look for (keywords or a short question)"
        ),
        tool(
            "forget_memory",
            "Delete a memory that is wrong or outdated (user said to forget something, or you found a contradiction). Provide the id or the exact/recognizable text.",
            "id_or_text" to "Memory id or the text (or distinctive part) to delete"
        )
    )

    /**
     * Streaming chat completion with FUNCTION CALLING when the server
     * supports it: the enabled tools are declared up front; if the model
     * wants fresh facts it emits a tool_call delta instead of guessing.
     * [toolsEnabled] gates the declaration; [toolExchanges] replays every
     * completed tool exchange (assistant tool_call + result) so the model
     * can chain MULTIPLE tools per turn.
     *
     * [allowWebSearch] is false on every round after the first: the web
     * search runs at most once per turn, but the Android abilities and the
     * memory tools stay declared.
     */
    fun chat(
        messages: List<Triple<String, String, String?>>,
        systemPrompt: String,
        toolsEnabled: Boolean = false,
        toolExchanges: List<ToolExchange> = emptyList(),
        allowWebSearch: Boolean = true,
        /**
         * The chat's own switch for the web search (null = the user's
         * setting). True turns it on even if the setting is off.
         */
        webSearchOverride: Boolean? = null,
        /**
         * The tools THIS request may declare (the ability ids +
         * "web_search" + "memory"). Null = the user's own settings. A
         * scheduled task passes its own list (chosen at creation time).
         */
        allowedTools: List<String>? = null,
        /**
         * The chat's own switches for the device abilities (the "+" menu
         * of the chat screen). An ability set to FALSE is not declared in
         * THIS chat. Null = no chat-level override.
         */
        toolOverrides: Map<String, Boolean>? = null,
        /**
         * A different configuration for THIS request (the scheduled
         * task falls back to the cloud when the local server is down).
         */
        cfgOverride: com.taboia872.androidassist.settings.AppConfig? = null,
        /**
         * The id of THIS conversation. The DuckProxy uses it to map the
         * conversation to a duck.ai chat (the app resends the whole history
         * on every turn, so the history itself cannot identify it).
         */
        conversationId: String? = null
    ): Flow<StreamEvent> = flow {
        val cfg = cfgOverride ?: AppSettings.config.value
        if (cfg.baseUrl.isBlank()) {
            emit(StreamEvent.Error("No base URL configured — open Settings."))
            return@flow
        }
        if (cfg.model.isBlank()) {
            emit(StreamEvent.Error("No model selected — open Settings."))
            return@flow
        }
        val keys = AppSettings.keysFor(cfg.providerId)
        if (LlmProviders.byId(cfg.providerId).requiresKey && keys.isEmpty()) {
            emit(StreamEvent.Error("No API key configured — open Settings."))
            return@flow
        }
        // The DuckProxy has its own dialect (see LlmProviders.DUCKPROXY).
        val isDuckProxy = cfg.providerId == LlmProviders.DUCKPROXY.id
        // Backends that read the OpenAI-style `reasoning_effort` knob:
        // the DuckProxy and Obscurify (the local proxy translates the
        // llama.cpp dialect for the guest endpoint).
        val usesReasoningEffort = isDuckProxy ||
            cfg.providerId == LlmProviders.OBSCURIFY.id ||
            cfg.providerId == LlmProviders.OBSCURIFY_API.id

        val body = JSONObject().apply {
            put("model", cfg.model)
            put("stream", true)
            // No-think mode (local thinking models): llama-server and
            // compatible servers accept chat_template_kwargs; others ignore
            // the extra field harmlessly.
            //
            // The DuckProxy reads reasoning_effort (it maps it to the
            // reasoning button of the site), so the switch works there too.
            if (AppSettings.config.value.noThink) {
                if (usesReasoningEffort) {
                    // OpenAI-style reasoning knob (DuckProxy, Obscurify).
                    put("reasoning_effort", "none")
                } else {
                    // Local thinking models (llama.cpp and friends).
                    put("chat_template_kwargs", JSONObject().put("enable_thinking", false))
                }
            } else if (usesReasoningEffort) {
                // The switch is OFF: the model SHOULD think. These backends
                // only turn the reasoning on when they are told to.
                put("reasoning_effort", "low")
            }
            // Tool specs + the NAMES actually declared. The names feed the
            // system prompt block (the model is told what it can call RIGHT
            // NOW) and are read back from the very same specs, so the prompt
            // and the declared tools can never drift apart.
            val (specs, declaredToolNames) = buildSpecs(
                cfg, toolsEnabled, allowWebSearch, allowedTools, webSearchOverride,
                toolOverrides
            )
            if (specs.length() > 0) {
                put("tools", specs)
                put("tool_choice", "auto")
            }
            // The web search runs at most ONCE per turn: on the following
            // rounds it is neither declared nor disabled — it is already
            // spent, and the prompt says so (otherwise the model would think
            // the user switched it off).
            val usedUpToolNames = if (
                !allowWebSearch && AppSettings.config.value.webSearchEnabled
            ) listOf("web_search") else emptyList()
            val effectivePrompt = systemPrompt +
                ToolCatalog.availabilityBlock(
                    declaredToolNames, usedUpToolNames,
                    slim = AppSettings.config.value.slimPrompt
                )
            put("messages", JSONArray().apply {
                if (effectivePrompt.isNotBlank()) {
                    put(JSONObject().put("role", "system").put("content", effectivePrompt))
                }
                // THE CONVERSATION COMES FIRST, the tool exchanges of this
                // turn come AFTER it. The order is what the model reads:
                // the request that caused the call MUST be seen before the
                // call itself. With the exchanges first, the model read
                // "schedule_task was already called" and called it AGAIN
                // (the duplicate-task loop). This is also the OpenAI order:
                // user -> assistant(tool_calls) -> tool(result).
                for ((role, content, image) in messages) {
                    if (image != null) {
                        // OpenAI vision shape: content is an array of typed parts
                        put(JSONObject().apply {
                            put("role", role)
                            put("content", JSONArray().apply {
                                put(JSONObject().apply {
                                    put("type", "text")
                                    put("text", content)
                                })
                                put(JSONObject().apply {
                                    put("type", "image_url")
                                    put("image_url", JSONObject()
                                        .put("url", "data:image/jpeg;base64,$image"))
                                })
                            })
                        })
                    } else {
                        put(JSONObject().put("role", role).put("content", content))
                    }
                }
                // ...and NOW the tool exchanges of this turn, after the
                // conversation they belong to. Each pair is the assistant
                // message that made the call (+ any partial answer it wrote
                // before calling) followed by the tool result.
                toolExchanges.forEach { ex ->
                    put(JSONObject().apply {
                        put("role", "assistant")
                        if (ex.assistantContent.isNotBlank()) {
                            put("content", ex.assistantContent)
                        }
                        put("tool_calls", JSONArray().put(JSONObject().apply {
                            put("id", ex.callId)
                            put("type", "function")
                            put("function", JSONObject().apply {
                                put("name", ex.callName)
                                // The REAL arguments the model sent — not "{}".
                                put("arguments", ex.argsJson.ifBlank { "{}" })
                            })
                        }))
                    })
                    put(JSONObject().apply {
                        put("role", "tool")
                        put("tool_call_id", ex.callId)
                        put("content", ex.result)
                    })
                }
            })
        }

        // HttpURLConnection (not Https): custom endpoints may be plain http
        // (e.g. Ollama on http://192.168.0.10:11434/v1) and openConnection()
        // returns a plain connection for those.
        //
        // KEY ROTATION: the candidate keys of this provider are tried in the
        // order of the global strategy. A key the server REJECTS (401/403/429)
        // never aborts the request — the next candidate is tried and only
        // when EVERY key fails the error surfaces.
        val strategy = AppSettings.config.value.keyRotationStrategy
        val slot = cfg.providerId
        val candidateKeys = if (keys.isEmpty()) listOf("") else keys
        val order = KeyRotation.candidates(slot, candidateKeys, strategy)

        var conn: HttpURLConnection? = null
        var chosenIdx = -1
        var lastErr = ""
        var lastCode = 0

        for (idx in order) {
            val key = candidateKeys[idx]
            val c = Net.open("${cfg.baseUrl.trimEnd('/')}/chat/completions").apply {
                requestMethod = "POST"
                connectTimeout = 30_000
                // A LOCAL model (llama.cpp no celular) responde bem mais
                // devagar que a nuvem — 5 a 10 tok/s. Com 120 s o app
                // cortava a resposta no meio.
                // The DuckProxy drives a real browser: the answer can take
                // longer than the usual 120 s (its own limit is 180 s).
                readTimeout = if (isDuckProxy || isLocalEndpoint(cfg.baseUrl)) 300_000 else 120_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                if (key.isNotBlank()) setRequestProperty("Authorization", "Bearer $key")
                // The DuckProxy maps this id to a duck.ai chat. Without it,
                // the app (which resends the whole history on every turn)
                // would open a NEW chat on every message.
                if (isDuckProxy && !conversationId.isNullOrBlank()) {
                    setRequestProperty("X-Conversation-Id", conversationId)
                }
            }
            try {
                c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                if (c.responseCode == 200) {
                    conn = c
                    chosenIdx = idx
                    break
                }
                val code = c.responseCode
                val err = c.errorStream?.bufferedReader()?.readText()?.take(300) ?: "no body"
                lastCode = code
                lastErr = "HTTP $code: $err"
                c.disconnect()
                // 401/403/429 = the key was rejected or exhausted -> next one
                if (code == 401 || code == 403 || code == 429) {
                    KeyRotation.advanceOnFailure(slot, idx, strategy, candidateKeys.size)
                    continue
                }
                // Any other HTTP error is not a key problem -> give up
                emit(StreamEvent.Error(lastErr))
                return@flow
            } catch (e: Exception) {
                try { c.disconnect() } catch (e2: Exception) { }
                emit(StreamEvent.Error(e.message ?: e.javaClass.simpleName))
                return@flow
            }
        }

        val streamConn = conn
        if (streamConn == null) {
            // Every candidate key failed (401/403/429) — surface the last error
            emit(
                StreamEvent.Error(
                    if (lastErr.isNotBlank()) lastErr
                    else "HTTP $lastCode: no key worked"
                )
            )
            return@flow
        }
        // Only real keys count for the rotation state (local servers have none)
        if (chosenIdx >= 0 && keys.isNotEmpty()) {
            KeyRotation.markUsed(slot, chosenIdx, strategy)
        }

        // Legacy text-format tool calls (some cloud models): buffered while a
        // <function=...> block is open.
        var toolCallTextBuffer: String? = null

        // Streamed tool-call accumulators (arguments arrive in fragments)
        val pendingToolIds = mutableMapOf<Int, String>()
        val pendingToolNames = mutableMapOf<Int, String>()
        val pendingToolArgs = mutableMapOf<Int, String>()

        activeConn = streamConn
        try {
            // Decode with the charset the SERVER declared (falling back to
            // UTF-8). Using the platform default mangled accented text
            // whenever a provider answered with a different charset — the
            // model then wrote the mojibake into the file.
            val responseCharset = charsetOf(streamConn.contentType)
            BufferedReader(InputStreamReader(streamConn.inputStream, responseCharset)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    val l = line ?: continue
                    if (!l.startsWith("data: ")) continue
                    val data = l.removePrefix("data: ").trim()
                    if (data == "[DONE]") break
                    if (data.isEmpty()) continue

                    // A server can report a failure INSIDE the stream
                    // (HTTP 200 + an error frame). The frame carries no
                    // "choices" — skipping it silently left the user with
                    // an empty answer and no explanation.
                    val frame = JSONObject(data)
                    val frameError = frame.optJSONObject("error")
                    if (frameError != null) {
                        emit(StreamEvent.Error(
                            frameError.optString("message", "The server reported an error.")
                        ))
                        break
                    }
                    val delta = frame
                        .optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("delta")
                        ?: continue

                    // Reasoning tokens (DeepSeek-R1 style), also common as "reasoning".
                    //
                    // ORDER MATTERS: the backend closes the thinking phase and
                    // opens the answer in the SAME delta (the last reasoning
                    // token travels together with the first content token).
                    // Emitting the content FIRST made the answer block open,
                    // then the reasoning closed it and opened a reasoning
                    // block — the first token of the answer ended up alone in
                    // its own bubble and the rest of the answer came in
                    // another one (user report).
                    //
                    // Reasoning comes FIRST so the thinking block is closed
                    // and the answer opens clean with its first token.
                    val reasoning = delta.opt("reasoning_content") ?: delta.opt("reasoning")
                    // Whitespace-only reasoning is padding, not thought: it
                    // must not open a block (it split the answer the same way).
                    if (reasoning is String && reasoning.isNotBlank()) {
                        emit(StreamEvent.Reasoning(reasoning))
                    }

                    val content = delta.opt("content")
                    if (content is String && content.isNotEmpty()) {
                        // Some cloud models (Ollama Cloud, Groq) emit tool calls
                        // as TEXT in the legacy format on the follow-up round
                        // (tools are not re-declared there):
                        //   <function=set_alarm><parameter=label>...</parameter></function>
                        // Buffer it while the pattern is open; emit a REAL
                        // ToolCall when it closes instead of leaking the syntax
                        // into the chat bubble (user report).
                        if (toolCallTextBuffer != null || content.contains("<function=")) {
                            toolCallTextBuffer = (toolCallTextBuffer ?: "") + content
                            if (toolCallTextBuffer!!.contains("</function>")) {
                                parseLegacyToolCall(toolCallTextBuffer!!)?.let { emit(it) }
                                toolCallTextBuffer = null
                            }
                        } else {
                            emit(StreamEvent.Content(content))
                        }
                    }

                    // Tool calls (streamed function-call deltas). Arguments
                    // arrive FRAGMENTED across deltas — accumulate them and
                    // emit ONE ToolCall with the complete query at the end.
                    val toolCalls = delta.optJSONArray("tool_calls")
                    if (toolCalls != null) {
                        for (t in 0 until toolCalls.length()) {
                            val tc = toolCalls.optJSONObject(t) ?: continue
                            val idx = tc.optInt("index", 0)
                            val id = tc.optJSONObject("id")
                            val callId = if (id is String && id.isNotBlank()) id
                            else pendingToolIds.getOrElse(idx) { "call_$idx" }
                            pendingToolIds[idx] = callId
                            val fn = tc.optJSONObject("function") ?: continue
                            if (fn.optString("name", "").isNotBlank()) {
                                pendingToolNames[idx] = fn.optString("name")
                            }
                            val args = fn.opt("arguments")
                            when (args) {
                                is String -> pendingToolArgs[idx] = (pendingToolArgs[idx] ?: "") + args
                                is org.json.JSONObject -> pendingToolArgs[idx] = args.toString()
                            }
                        }
                    }
                }
            }
            // Unterminated legacy block: the model truncated mid-call — drop it
            toolCallTextBuffer = null

            // Stream ended: assemble and emit any complete tool calls
            for ((idx, callId) in pendingToolIds) {
                val name = pendingToolNames[idx] ?: continue
                val rawArgs = pendingToolArgs[idx] ?: ""
                emit(StreamEvent.ToolCall(callId, name, rawArgs))
            }
        } catch (e: Exception) {
            emit(StreamEvent.Error(e.message ?: e.javaClass.simpleName))
        } finally {
            activeConn = null
            streamConn.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    /**
     * The charset of an HTTP response, from its Content-Type.
     *
     * Falls back to UTF-8 (the JSON default) when the header is missing or
     * names a charset the JVM does not know.
     */
    private fun charsetOf(contentType: String?): java.nio.charset.Charset {
        if (!contentType.isNullOrBlank()) {
            val idx = contentType.indexOf("charset=", ignoreCase = true)
            if (idx >= 0) {
                val name = contentType.substring(idx + 8)
                    .split(';', ' ').first().trim()
                    .trim('"', '\'', ',')
                if (name.isNotBlank()) {
                    try {
                        return java.nio.charset.Charset.forName(name)
                    } catch (e: Exception) {
                        // Unknown charset -> keep UTF-8.
                    }
                }
            }
        }
        return java.nio.charset.StandardCharsets.UTF_8
    }

    /**
     * Parse the legacy TEXT tool-call format emitted by some models even on
     * cloud providers (Ollama Cloud, Groq — user report):
     *   <function=set_alarm><parameter=label>Bom dia</parameter></function>
     * Returns null when malformed.
     */
    private fun parseLegacyToolCall(text: String): StreamEvent? {
        val nameMatch = Regex("<function=([a-zA-Z_][a-zA-Z0-9_]*)>").find(text)
            ?: return null
        val name = nameMatch.groupValues[1]
        val body = text.substring(nameMatch.range.last + 1)
            .substringBefore("</function>")
        val args = JSONObject()
        Regex("<parameter=([a-zA-Z_][a-zA-Z0-9_]*)>(.*?)</parameter>", RegexOption.DOT_MATCHES_ALL)
            .findAll(body).forEach { m ->
                args.put(m.groupValues[1], m.groupValues[2].trim())
            }
        if (args.length() == 0) {
            val rest = body.trim().removePrefix("(").removeSuffix(")")
            if (rest.isNotBlank()) args.put("query", rest)
        }
        return StreamEvent.ToolCall(
            "call_legacy_${System.currentTimeMillis()}", name, args.toString()
        )
    }
}
