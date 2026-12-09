package com.dhun.music.data.lyrics

import com.dhun.music.data.local.SettingsStore
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

data class TranslateRequest(
    val q: String,
    val source: String = "auto",
    val target: String,
    val format: String = "text"
)

data class TranslateResponse(
    @SerializedName("translatedText") val translatedText: String? = null,
    val error: String? = null
)

/**
 * Talks to a LibreTranslate-compatible server the user configures themselves.
 * No translation key ships with the app, and nothing is sent anywhere until the
 * user adds a server URL in Settings.
 */
class LyricsTranslator(
    private val client: OkHttpClient,
    private val gson: Gson,
    private val settings: SettingsStore
) {

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    suspend fun isConfigured(): Boolean = settings.translatorUrl.first().isNotBlank()

    suspend fun translate(lines: List<String>, target: String): Result<List<String>> = runCatching {
        val baseUrl = settings.translatorUrl.first().trim()
        if (baseUrl.isBlank()) {
            throw IllegalStateException("Translation server set nahi hai (Settings → Lyrics).")
        }
        if (lines.isEmpty()) return@runCatching emptyList()

        val joined = lines.joinToString("\n")
        val body = gson.toJson(TranslateRequest(q = joined, target = target))
        val request = Request.Builder()
            .url(baseUrl.trimEnd('/') + "/translate")
            .post(body.toRequestBody(jsonType))
            .build()

        withContext(Dispatchers.IO) {
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("Translation server error (${response.code})")
                }
                val parsed = gson.fromJson(text, TranslateResponse::class.java)
                val translated = parsed?.translatedText
                    ?: throw IllegalStateException(parsed?.error ?: "Translation khaali aayi")
                val parts = translated.split("\n")
                if (parts.size == lines.size) {
                    parts
                } else {
                    // Provider merged/split lines: fall back to per-line calls.
                    translateOneByOne(baseUrl, lines, target)
                }
            }
        }
    }

    private suspend fun translateOneByOne(
        baseUrl: String,
        lines: List<String>,
        target: String
    ): List<String> = withContext(Dispatchers.IO) {
        lines.take(80).map { line ->
            if (line.isBlank()) {
                ""
            } else {
                runCatching {
                    val body = gson.toJson(TranslateRequest(q = line, target = target))
                    val request = Request.Builder()
                        .url(baseUrl.trimEnd('/') + "/translate")
                        .post(body.toRequestBody(jsonType))
                        .build()
                    client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) return@use line
                        gson.fromJson(response.body?.string(), TranslateResponse::class.java)
                            ?.translatedText ?: line
                    }
                }.getOrDefault(line)
            }
        }
    }
}
