package com.luma.agent.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class ChatTurn(val role: String, val text: String)

class GeminiApi {
    companion object {
        const val MODEL = "gemini-2.5-flash-lite"
        private const val ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent"
    }

    suspend fun reply(apiKey: String, history: List<ChatTurn>): String = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "Добавь API-ключ Gemini в настройках." }
        require(history.isNotEmpty()) { "Сообщение пустое." }

        val contents = JSONArray()
        history.takeLast(16).forEach { turn ->
            contents.put(
                JSONObject()
                    .put("role", if (turn.role == "assistant") "model" else "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", turn.text)))
            )
        }
        val body = JSONObject()
            .put("systemInstruction", JSONObject().put(
                "parts",
                JSONArray().put(JSONObject().put(
                    "text",
                    "Ты — LUMA, полезный персональный AI-помощник. Отвечай на языке пользователя, ясно, дружелюбно и по делу. Не утверждай, что выполнил действия вне приложения."
                ))
            ))
            .put("contents", contents)
            .put("generationConfig", JSONObject().put("temperature", 0.7).put("maxOutputTokens", 2048))

        val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("x-goog-api-key", apiKey)
        }
        try {
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val detail = runCatching {
                    JSONObject(response).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty()
                throw IOException(
                    when (status) {
                        400, 403 -> "Gemini отклонил запрос. Проверь API-ключ и доступ к модели."
                        429 -> "Превышен бесплатный лимит Gemini. Попробуй позже."
                        else -> detail.ifBlank { "Ошибка сервера Gemini (HTTP $status)." }
                    }
                )
            }
            val json = JSONObject(response)
            val candidates = json.optJSONArray("candidates")
            val parts = candidates?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
            val text = buildString {
                if (parts != null) {
                    for (i in 0 until parts.length()) {
                        val part = parts.optJSONObject(i)
                        if (part != null) append(part.optString("text"))
                    }
                }
            }.trim()
            if (text.isBlank()) throw IOException("Gemini вернул пустой ответ. Попробуй переформулировать запрос.")
            text
        } finally {
            connection.disconnect()
        }
    }
}
