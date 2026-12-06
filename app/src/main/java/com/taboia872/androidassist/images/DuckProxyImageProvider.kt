package com.taboia872.androidassist.images

import com.taboia872.androidassist.net.Net
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * The Duck.ai image generation, through the DuckProxy.
 *
 * The proxy speaks the OpenAI Images shape (POST /v1/images/generations),
 * so this provider and the Gemini one answer the same contract: the app
 * does not know which one produced the image.
 */
class DuckProxyImageProvider : ImageProvider {

    override val id: String = ImageProviders.DUCKPROXY
    override val label: String = "Duck.ai (DuckProxy)"
    override val models: List<ImageModel> = emptyList()
    override val requiresKey: Boolean = false

    override suspend fun generate(
        prompt: String,
        size: String?,
        model: String?,
        apiKey: String?
    ): ImageResult = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("model", model ?: "gpt-6-luna")
            put("prompt", prompt)
            put("n", 1)
            if (!size.isNullOrBlank()) put("size", size)
        }

        val base = com.taboia872.androidassist.settings.AppSettings.duckProxyBaseUrl()
        val conn = Net.open("${base.trimEnd('/')}/images/generations").apply {
            requestMethod = "POST"
            connectTimeout = 30_000
            // The DuckProxy drives a real browser: the image takes ~13 s.
            readTimeout = 180_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
        }

        try {
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.readText().orEmpty()

            if (code !in 200..299) {
                throw ImageProviderException(
                    "The DuckProxy answered HTTP $code: ${text.take(300)}"
                )
            }

            val payload = JSONObject(text)
            val data = payload.optJSONArray("data")
            if (data == null || data.length() == 0) {
                throw ImageProviderException("The DuckProxy returned no image.")
            }
            val first = data.optJSONObject(0)
            if (first == null) {
                throw ImageProviderException("The DuckProxy returned no image data.")
            }
            val b64 = first.optString("b64_json", "")
            if (b64.isBlank()) {
                throw ImageProviderException("The DuckProxy returned no image data.")
            }

            val revised = first.optString("revised_prompt", "")
            val shape = first.optString("size", "")
            ImageResult(
                base64 = b64,
                mime = "image/jpeg",
                revisedPrompt = if (revised.isBlank()) null else revised,
                size = if (shape.isBlank()) null else shape
            )
        } finally {
            try { conn.disconnect() } catch (e: Exception) { }
        }
    }
}

/** The failure of an image generation, with the message for the user. */
class ImageProviderException(message: String) : Exception(message)
