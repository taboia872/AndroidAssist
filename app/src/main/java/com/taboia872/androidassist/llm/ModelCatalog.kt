package com.taboia872.androidassist.llm

import com.taboia872.androidassist.net.Net
import com.taboia872.androidassist.settings.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * One model with STRUCTURED capabilities — the UI renders a compact single
 * line ("128K · vision · audio-in") and sorts by context or capability.
 */
data class ModelInfo(
    val id: String,
    val name: String,
    /** Short one-line capability summary, provider-agnostic. */
    val desc: String,
    val supportsVision: Boolean,
    val isFree: Boolean,
    val contextLength: Int = 0,
    val audioIn: Boolean = false,
    val audioOut: Boolean = false,
    val imageGen: Boolean = false,
    /** Ranking hint: more capabilities = higher score. */
    val capabilityScore: Int = 0
)

/**
 * Live model catalog from any OpenAI-compatible GET /models endpoint.
 * 5-minute in-memory cache per (baseUrl, apiKey).
 *
 * UNIFORM RENDERING across providers (user request): every model shows
 * context size and capability tags (vision / audio-in / audio-out /
 * image-gen / omni) parsed from whatever shape the server gives —
 * OpenRouter nests under architecture/top_provider, Groq exposes
 * input_modalities/output_modalities, Ollama usually only ids.
 * Pricing shows ONLY on OpenRouter (the single provider where free/paid
 * coexist meaningfully for the user).
 */
object ModelCatalog {

    private const val CACHE_TTL_MS = 5 * 60 * 1000L

    private class Cached(
        val baseUrl: String,
        val apiKey: String,
        val models: List<ModelInfo>,
        val fetchedAt: Long
    )

    @Volatile
    private var cache: Cached? = null

    fun cached(baseUrl: String, apiKey: String): List<ModelInfo>? =
        cache?.takeIf {
            it.baseUrl == baseUrl.trimEnd('/') && it.apiKey == apiKey &&
                System.currentTimeMillis() - it.fetchedAt < CACHE_TTL_MS
        }?.models

    /**
     * Fetch the catalog. Errors surface as Result.failure — caller decides.
     * [slot] (when not blank) makes the fetch use ALL keys of that slot with
     * the rotation strategy; otherwise the single [apiKey] is used.
     */
    suspend fun fetch(
        baseUrl: String,
        apiKey: String,
        forceRefresh: Boolean = false,
        slot: String = ""
    ): Result<List<ModelInfo>> = withContext(Dispatchers.IO) {
        val url = baseUrl.trimEnd('/')
        if (url.isBlank()) return@withContext Result.failure(IllegalArgumentException("Base URL is empty"))
        if (!forceRefresh) {
            cached(url, apiKey)?.let { return@withContext Result.success(it) }
        }
        runCatching {
            // Key rotation: a key the server rejects (401/403/429) is not
            // fatal — the next candidate is tried.
            val keys = if (slot.isNotBlank()) AppSettings.keysFor(slot)
                else if (apiKey.isNotBlank()) listOf(apiKey) else emptyList()
            val rotSlot = if (slot.isNotBlank()) slot else "modelcatalog:$url"
            val strategy = AppSettings.config.value.keyRotationStrategy
            val order = if (keys.isEmpty()) listOf(0)
                else KeyRotation.candidates(rotSlot, keys, strategy)
            var lastErr: Exception? = null
            for (idx in order) {
                val key = if (keys.isEmpty()) "" else keys[idx]
                val conn = Net.open("$url/models").apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    // The DuckProxy reads the catalog from the duck.ai page
                    // through a real browser: the first call takes ~12 s
                    // (it opens Chromium and navigates). The usual 15 s was
                    // right on the edge and the list sometimes failed.
                    readTimeout = if (isDuckProxyUrl(url)) 60_000 else 15_000
                    setRequestProperty("Accept", "application/json")
                    if (key.isNotBlank()) setRequestProperty("Authorization", "Bearer $key")
                }
                try {
                    if (conn.responseCode != 200) {
                        val code = conn.responseCode
                        if (code == 401 || code == 403 || code == 429) {
                            throw KeyRotation.KeyRejected(code, "HTTP $code")
                        }
                        throw RuntimeException("HTTP ${conn.responseCode}")
                    }
                    val models = parse(conn.inputStream.bufferedReader().readText(), url)
                    if (models.isEmpty()) throw RuntimeException("Server returned no models")
                    if (keys.isNotEmpty()) KeyRotation.markUsed(rotSlot, idx, strategy)
                    cache = Cached(url, apiKey, models, System.currentTimeMillis())
                    return@runCatching models
                } catch (e: KeyRotation.KeyRejected) {
                    lastErr = e
                    if (keys.isNotEmpty()) {
                        KeyRotation.advanceOnFailure(rotSlot, idx, strategy, keys.size)
                    }
                } finally {
                    conn.disconnect()
                }
            }
            throw lastErr ?: RuntimeException("No model catalog available")
        }
    }

    private fun JSONArray?.strings(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).map { optString(it) }.filter { it.isNotBlank() }
    }

    private fun JSONObject?.strList(vararg keys: String): List<String> {
        if (this == null) return emptyList()
        for (k in keys) {
            val arr = optJSONArray(k) ?: continue
            return arr.strings()
        }
        return emptyList()
    }

    /**
     * Is this the DuckProxy? It answers the catalog through a browser, so
     * it needs more patience than a normal API.
     */
    private fun isDuckProxyUrl(url: String): Boolean =
        AppSettings.config.value.providerId == LlmProviders.DUCKPROXY.id ||
            url.contains("127.0.0.1:3000") || url.contains("localhost:3000")

    /**
     * Is this an Obscurify endpoint? Either the official API or the local
     * guest proxy (which serves the same catalog shape).
     */
    private fun isObscurifyUrl(url: String): Boolean =
        AppSettings.config.value.providerId == LlmProviders.OBSCURIFY.id ||
            AppSettings.config.value.providerId == LlmProviders.OBSCURIFY_API.id ||
            url.contains("obscurify", ignoreCase = true) ||
            url.contains("127.0.0.1:8898") || url.contains("localhost:8898")

    /**
     * Map a /models JSON body onto ModelInfo. Field shapes differ per
     * provider — everything is normalized into the same compact line.
     */
    fun parse(body: String, baseUrl: String = ""): List<ModelInfo> {
        // Provider identity comes from the BASE URL — never from the model id:
        // Groq ids now look like "openai/gpt-oss-120b" and were being
        // mistaken for OpenRouter (pricing leaked back into the list).
        val isOpenRouter = baseUrl.contains("openrouter", ignoreCase = true)
        // Obscurify.ai: one key, 400+ models, priced per token like
        // OpenRouter, but it names the fields its own way (see below).
        // The local proxy speaks the same shape, so it counts too.
        val isObscurify = isObscurifyUrl(baseUrl)

        val data: JSONArray = JSONObject(body).optJSONArray("data") ?: JSONArray()
        val out = ArrayList<ModelInfo>(data.length())
        for (i in 0 until data.length()) {
            val m = data.optJSONObject(i) ?: continue
            val id = m.optString("id", "")
            if (id.isEmpty()) continue

            val name = m.optString("name", "").ifEmpty { id }

            // --- modalities across provider shapes ---
            val arch = m.optJSONObject("architecture")
            val inMods = m.strList("input_modalities").ifEmpty { arch.strList("input_modalities") }
            val outMods = m.strList("output_modalities").ifEmpty { arch.strList("output_modalities") }
            val capsObj = m.optJSONObject("capabilities")
            // Obscurify says "images": true (it can READ images) and lists the
            // models that DRAW them under pricing.image_output.
            val supportsVision = inMods.any { it.equals("image", true) } ||
                (capsObj != null && (capsObj.optString("vision") == "true" || capsObj.has("input_image"))) ||
                (isObscurify && m.optBoolean("images", false))

            val audioIn = inMods.any { it.equals("audio", true) }
            val audioOut = outMods.any { it.equals("audio", true) }
            val pricing = m.optJSONObject("pricing")
            val imageGen = outMods.any { it.equals("image", true) } ||
                (pricing != null && pricing.optDouble("image_output", 0.0) > 0.0)
            val omni = supportsVision && audioIn && audioOut

            // Context: OpenRouter nests it under top_provider, Groq/OpenAI
            // use "context_window", Obscurify uses a top-level
            // "context_length". Take the first one that is actually set.
            val context = m.optJSONObject("top_provider")?.optInt("context_length", 0)
                ?.takeIf { it > 0 }
                ?: m.optInt("context_window", 0).takeIf { it > 0 }
                ?: m.optInt("context_length", 0)

            // --- pricing: OpenRouter and Obscurify (both price per token) ---
            val promptPrice = pricing?.optString("prompt", "0")?.toDoubleOrNull() ?: 0.0
            val showsPrice = (isOpenRouter || isObscurify) && pricing != null
            val isFree = !showsPrice || id.endsWith(":free") || promptPrice == 0.0

            // --- compact uniform line ---
            val desc = buildString {
                if (showsPrice) {
                    if (isFree) append("Free")
                    else append(String.format("$%.2f/M", promptPrice * 1_000_000))
                    append(" · ")
                }
                if (context > 0) {
                    append(if (context >= 1000) "${context / 1000}K" else "$context")
                    append(" ctx")
                }
                val tags = buildList {
                    if (omni) add("omni") else {
                        if (supportsVision) add("vision")
                        if (audioIn) add("audio-in")
                        if (audioOut) add("audio-out")
                    }
                    if (imageGen) add("image-gen")
                }
                tags.forEach { t ->
                    if (isNotEmpty()) append(" · ")
                    append(t)
                }
            }

            val score = (if (supportsVision) 2 else 0) + (if (audioIn) 1 else 0) +
                (if (audioOut) 1 else 0) + (if (imageGen) 2 else 0) +
                (if (omni) 1 else 0) + (if (context >= 128_000) 1 else 0)

            out.add(ModelInfo(
                id = id, name = name, desc = desc,
                supportsVision = supportsVision, isFree = isFree,
                contextLength = context,
                audioIn = audioIn, audioOut = audioOut, imageGen = imageGen,
                capabilityScore = score
            ))
        }
        return out
    }
}
