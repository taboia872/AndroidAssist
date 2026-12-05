package com.taboia872.androidassist.tts

import android.media.MediaPlayer
import android.util.Log
import com.taboia872.androidassist.llm.KeyRotation
import com.taboia872.androidassist.net.Net
import com.taboia872.androidassist.settings.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

data class FishVoice(val id: String, val title: String)

/**
 * FishAudio online TTS (https://api.fish.audio/v1/tts).
 *
 * API SHAPE GOTCHA (confirmed in current docs): the MODEL goes in the
 * request HEADER ("model: s2.1-pro-free"), NOT in the JSON body. The body
 * carries reference_id (voice), format and sampling params. Free dev
 * tier = "s2.1-pro-free". Voice list comes from POST /v1/model with
 * page_size — same live-catalog pattern as the LLM model picker.
 *
 * Playback: response bytes (mp3) are spooled to a temp file and played
 * with MediaPlayer. Failures surface through TtsManager.state — never
 * silent.
 */
object FishTts {

    private const val TAG = "FishTts"
    private const val ENDPOINT = "https://api.fish.audio/v1/tts"
    private const val MODELS_ENDPOINT = "https://api.fish.audio/v1/model"

    private var player: MediaPlayer? = null

    private val _state = MutableStateFlow<TtsManager.TtsState>(TtsManager.TtsState.Idle)
    val state: StateFlow<TtsManager.TtsState> = _state

    fun hasKey(): Boolean = AppSettings.keysFor("fish").isNotEmpty()

    /**
     * List voices from FishAudio's public catalog: GET /model (root path).
     * Server-side SEARCH via title= param (empirically confirmed —
     * e.g. ?title=goku returns all goku voices) and PAGINATION via
     * page_number (has_more=true means more pages exist).
     */
    data class VoicePage(
        val voices: List<FishVoice>,
        val hasMore: Boolean
    )

    suspend fun listVoices(
        language: String = "",
        search: String = "",
        pageNumber: Int = 1
    ): Result<VoicePage> = withContext(Dispatchers.IO) {
        val keys = AppSettings.keysFor("fish")
        if (keys.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("No FishAudio API key")
            )
        }
        runCatching {
            val langQ = if (language.isNotBlank()) "&language=$language" else ""
            val searchQ = if (search.isNotBlank())
                "&title=" + java.net.URLEncoder.encode(search, "UTF-8") else ""
            val url = "https://api.fish.audio/model?page_size=50" +
                "&page_number=$pageNumber$langQ$searchQ"
            // Key rotation: a rejected key (401/403/429) is retried with the
            // next candidate before giving up.
            val strategy = AppSettings.config.value.keyRotationStrategy
            val order = KeyRotation.candidates("fish", keys, strategy)
            var lastErr: Exception? = null
            for (idx in order) {
                val key = keys[idx]
                val conn = Net.open(url).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("Authorization", "Bearer $key")
                    setRequestProperty("Accept", "application/json")
                }
                try {
                    if (conn.responseCode != 200) {
                        val code = conn.responseCode
                        if (code == 401 || code == 403 || code == 429) {
                            throw KeyRotation.KeyRejected(code, "FishAudio HTTP $code")
                        }
                        throw RuntimeException("HTTP ${conn.responseCode}")
                    }
                    val root = JSONObject(conn.inputStream.bufferedReader().readText())
                    val items = root.optJSONArray("items") ?: org.json.JSONArray()
                    val out = ArrayList<FishVoice>(items.length())
                    for (i in 0 until items.length()) {
                        val item = items.optJSONObject(i) ?: continue
                        val id = item.optString("_id", "")
                        if (id.isEmpty()) continue
                        val title = item.optString("title", "").ifEmpty { "Voice $id" }
                        out.add(FishVoice(id, title))
                    }
                    KeyRotation.markUsed("fish", idx, strategy)
                    return@runCatching VoicePage(out, root.optBoolean("has_more", false))
                } catch (e: KeyRotation.KeyRejected) {
                    lastErr = e
                    KeyRotation.advanceOnFailure("fish", idx, strategy, keys.size)
                } finally {
                    conn.disconnect()
                }
            }
            throw lastErr ?: RuntimeException("FishAudio: no key worked")
        }
    }

    suspend fun speak(text: String): Boolean = withContext(Dispatchers.IO) {
        val keys = AppSettings.keysFor("fish")
        if (keys.isEmpty()) {
            _state.value = TtsManager.TtsState.Failed("No FishAudio API key — add it in Settings")
            return@withContext false
        }
        val cfg = AppSettings.config.value

        // Strip markdown noise so the voice reads clean prose
        val clean = text
            .replace(Regex("```[\\s\\S]*?```"), " code block. ")
            .replace("```", " ")
            .replace(Regex("([*_~`#>]+)"), " ")
            .replace("|", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (clean.isEmpty()) return@withContext false

        _state.value = TtsManager.TtsState.Initializing
        try {
            val body = JSONObject().apply {
                put("text", clean)
                put("format", "mp3")
                put("mp3_bitrate", 128)
                put("latency", "balanced")
                put("normalize", true)
                // Selected voice; blank = platform default voice
                if (cfg.fishVoiceId.isNotBlank()) {
                    put("reference_id", cfg.fishVoiceId)
                }
            }

            // Key rotation: try each candidate until one is accepted.
            val strategy = AppSettings.config.value.keyRotationStrategy
            val order = KeyRotation.candidates("fish", keys, strategy)
            var lastErr: Exception? = null
            for (idx in order) {
                val key = keys[idx]
                val conn = Net.open(ENDPOINT).apply {
                    requestMethod = "POST"
                    connectTimeout = 20_000
                    readTimeout = 60_000
                    doOutput = true
                    setRequestProperty("Authorization", "Bearer $key")
                    setRequestProperty("Content-Type", "application/json")
                    // MODEL IN HEADER — FishAudio contract
                    setRequestProperty("model", cfg.fishModel.ifBlank { "s2.1-pro-free" })
                }
                try {
                    conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

                    val status = conn.responseCode
                    if (status != 200) {
                        val err = conn.errorStream?.bufferedReader()?.readText()?.take(200) ?: ""
                        Log.e(TAG, "FishAudio HTTP $status: $err")
                        if (status == 401 || status == 403 || status == 429) {
                            lastErr = KeyRotation.KeyRejected(status, "FishAudio HTTP $status")
                            KeyRotation.advanceOnFailure("fish", idx, strategy, keys.size)
                            continue
                        }
                        _state.value = TtsManager.TtsState.Failed("FishAudio HTTP $status")
                        return@withContext false
                    }

                    // Spool to cache file, then play
                    val outFile = File.createTempFile("fish_tts", ".mp3", null)
                    conn.inputStream.use { input ->
                        FileOutputStream(outFile).use { output ->
                            input.copyTo(output, 8192)
                        }
                    }
                    conn.disconnect()

                    KeyRotation.markUsed("fish", idx, strategy)
                    // Already speaking? The file waits in the queue instead
                    // of killing the audio that is playing.
                    if (player != null) {
                        pending.addLast(outFile)
                    } else {
                        play(outFile)
                    }
                    return@withContext true
                } catch (e: KeyRotation.KeyRejected) {
                    lastErr = e
                    KeyRotation.advanceOnFailure("fish", idx, strategy, keys.size)
                } catch (e: Exception) {
                    Log.e(TAG, "FishAudio failed", e)
                    _state.value = TtsManager.TtsState.Failed("FishAudio: ${e.message}")
                    return@withContext false
                } finally {
                    try { conn.disconnect() } catch (e2: Exception) { }
                }
            }
            _state.value = TtsManager.TtsState.Failed(
                "FishAudio: ${lastErr?.message ?: "no key worked"}"
            )
            false
        } catch (e: Exception) {
            Log.e(TAG, "FishAudio failed", e)
            _state.value = TtsManager.TtsState.Failed("FishAudio: ${e.message}")
            false
        }
    }

    /**
     * The audio files waiting to be played. The chat speaks each answer
     * block as it is ready, and the blocks of the same turn must be read
     * one after the other — without the queue, the second call would kill
     * the audio that was still playing.
     */
    private val pending = ArrayDeque<File>()

    /** Play the file, then the ones that piled up meanwhile. */
    private fun play(file: File) {
        stop()
        player = MediaPlayer().apply {
            setDataSource(file.absolutePath)
            setOnPreparedListener {
                it.start()
                _state.value = TtsManager.TtsState.Speaking("fish")
            }
            setOnCompletionListener {
                _state.value = TtsManager.TtsState.Ready
                it.release()
                player = null
                file.delete()
                // The next file of the queue starts now.
                pending.removeFirstOrNull()?.let { next -> play(next) }
            }
            setOnErrorListener { mp, what, extra ->
                _state.value = TtsManager.TtsState.Failed("Playback error $what/$extra")
                mp.release()
                player = null
                file.delete()
                true
            }
            prepare()
        }
    }

    fun stop() {
        // The queue dies with the current audio: stopping the speech means
        // stopping EVERYTHING that was about to be said.
        pending.clear()
        player?.let {
            try {
                if (it.isPlaying) it.stop()
                it.release()
            } catch (e: Exception) {
            }
        }
        player = null
        if (_state.value is TtsManager.TtsState.Speaking) _state.value = TtsManager.TtsState.Ready
    }
}
