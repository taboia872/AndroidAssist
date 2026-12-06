package com.taboia872.androidassist.images

/**
 * A provider that generates images.
 *
 * The app talks to EVERY image provider through this interface, so a new
 * one is a new implementation and nothing else changes: the chat model
 * calls the `generate_image` tool and the app routes it to the provider
 * chosen in the Settings.
 *
 * The interface is the extension point of the ORCHESTRATOR (the idea of an
 * app whose main model uses other models for what it cannot do itself):
 * a new capability (audio, vision, documents) is a new interface in this
 * package, with the same shape.
 */
interface ImageProvider {

    /** The id used in the Settings and in the `model` argument of the tool. */
    val id: String

    /** The name shown to the user. */
    val label: String

    /**
     * The models this provider offers, as (id, label).
     *
     * The chat model can pick one of them through the `model` argument of
     * the tool. An empty list means the provider has a single model.
     */
    val models: List<ImageModel>

    /** Does this provider need an API key? */
    val requiresKey: Boolean

    /**
     * Generates ONE image.
     *
     * @param prompt the prompt for the image, already distilled by the chat
     *   model: only what the image needs, without the conversation.
     * @param size the shape asked, in the OpenAI shape ("1024x1024"). A
     *   provider that does not take a size reads the shape from the prompt.
     * @param model the model asked for, or null for the default of the
     *   provider.
     */
    suspend fun generate(
        prompt: String,
        size: String?,
        model: String?,
        apiKey: String?
    ): ImageResult
}

/** A model of an image provider. */
data class ImageModel(
    val id: String,
    val label: String
)

/**
 * The outcome of an image generation.
 *
 * The image travels as base64 (without the data URL prefix): the app shows
 * it in the chat and the MODEL only gets a short text, because the ~300 kB
 * of base64 would blow up the history.
 */
data class ImageResult(
    /** The base64 of the image, without the data URL prefix. */
    val base64: String,
    /** The MIME type of the image ("image/jpeg", "image/png"). */
    val mime: String,
    /** The prompt the provider actually used, when it reports one. */
    val revisedPrompt: String? = null,
    /** The shape of the image that came back, when it is known. */
    val size: String? = null
)

/** The providers the app knows, by id. */
object ImageProviders {

    const val DUCKPROXY = "duckproxy"
    const val GEMINI = "gemini"

    /** The id of the provider chosen in the Settings. */
    fun current(): String = com.taboia872.androidassist.settings.AppSettings.imageProviderId

    /** The provider chosen in the Settings. */
    fun currentProvider(): ImageProvider? = byId(current())

    /** The provider of an id, or null when the id is unknown. */
    fun byId(id: String): ImageProvider? = when (id) {
        DUCKPROXY -> DuckProxyImageProvider()
        GEMINI -> GeminiImageProvider()
        else -> null
    }

    /** Every provider, for the Settings. */
    fun all(): List<ImageProvider> = listOf(
        DuckProxyImageProvider(),
        GeminiImageProvider()
    )
}
