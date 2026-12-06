package com.taboia872.androidassist.images

import com.taboia872.androidassist.net.Net
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * The Gemini image generation (the "Nano Banana" models).
 *
 * IMPORTANT: the Gemini OpenAI-compatible layer does NOT serve the Images
 * endpoint (it answers 404 "not supported for predict", and the quota of
 * the free tier for the image models is 0). The image models answer through
 * CHAT COMPLETIONS with the "modalities" field, and the image comes back
 * in message.images[].image_url.url as a data URL.
 *
 * The endpoint is the one of the OpenAI-compatible layer:
 * https://generativelanguage.googleapis.com/v1beta/openai
 */
class GeminiImageProvider : ImageProvider {

    override val id: String = ImageProviders.GEMINI
    override val label: String = "Gemini (Nano Banana)"
    override val requiresKey: Boolean = true

    override val models: List<ImageModel> = listOf(
        ImageModel("gemini-3.1-flash-image", "Nano Banana 2"),
        ImageModel("gemini-3-pro-image", "Gemini 3 Pro Image"),
        ImageModel("gemini-2.5-flash-image", "Gemini 2.5 Flash Image")
    )

    override suspend fun generate(
        prompt: String,
        size: String?,
        model: String?,
        apiKey: String?
    ): ImageResult = withContext(Dispatchers.IO) {
        val key = apiKey?.trim().orEmpty()
        if (key.isEmpty()) {
            throw ImageProviderException("The Gemini provider needs an API key.")
        }

        val body = JSONObject().apply {
            put("model", model ?: models.first().id)
            put("modalities", org.json.JSONArray().put("text").put("image"))
            put(
                "messages",
                org.json.JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("content", prompt)
                    }
                )
            )
        }

        val conn = Net.open("$BASE_URL/chat/completions").apply {
            requestMethod = "POST"
            connectTimeout = 30_000
            readTimeout = 180_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Authorization", "Bearer $key")
        }

        try {
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.readText().orEmpty()

            if (code !in 200..299) {
                throw ImageProviderException(
                    "Gemini answered HTTP $code: ${extractError(text)}"
                )
            }

            val payload = JSONObject(text)
            val choices = payload.optJSONArray("choices")
            val message = choices?.optJSONObject(0)?.optJSONObject("message")
            val images = message?.optJSONArray("images")
            if (images == null || images.length() == 0) {
                throw ImageProviderException("Gemini returned no image.")
            }

            val imageUrl = images.optJSONObject(0)?.optJSONObject("image_url")
            val url = imageUrl?.optString("url", "").orEmpty()
            if (url.isBlank()) {
                throw ImageProviderException("Gemini returned no image data.")
            }

            val comma = url.indexOf(',')
            if (comma < 0 || !url.startsWith("data:")) {
                throw ImageProviderException("Gemini returned an image in an unknown format.")
            }
            val mime = url.substring(5, comma).ifBlank { "image/png" }
            val base64 = url.substring(comma + 1)

            ImageResult(base64 = base64, mime = mime)
        } finally {
            try { conn.disconnect() } catch (e: Exception) { }
        }
    }

    /** The message of the error, without the whole JSON of the response. */
    private fun extractError(text: String): String {
        return try {
            val json = JSONObject(text)
            val error = json.opt("error")
            when (error) {
                is JSONObject -> error.optString("message", text).take(300)
                is org.json.JSONArray -> error.optJSONObject(0)
                    ?.optJSONObject("error")?.optString("message", text)?.take(300)
                    ?: text.take(300)
                else -> text.take(300)
            }
        } catch (e: Exception) {
            text.take(300)
        }
    }

    companion object {
        const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/openai"
    }
}
