package com.cuuu.mutai.net

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Минимальный сетевой слой без внешних библиотек. */
object Net {

    fun get(url: String, timeoutMs: Int = 20_000): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = timeoutMs
        connection.readTimeout = timeoutMs
        connection.requestMethod = "GET"
        connection.setRequestProperty("User-Agent", "MutAI/1.0 (educational app)")
        return try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) throw IOException("HTTP $code: ${body.take(160)}")
            body
        } finally {
            connection.disconnect()
        }
    }

    /** OpenAI-совместимый chat/completions. endpoint например https://api.openai.com/v1 */
    fun chatCompletion(
        endpoint: String,
        apiKey: String,
        model: String,
        question: String,
        timeoutMs: Int = 30_000
    ): String {
        val url = endpoint.trim().trimEnd('/') + "/chat/completions"
        val system = "{\"role\":\"system\",\"content\":\"Ты MutAI — дружелюбный репетитор по нейросетям. " +
            "Отвечай кратко, понятно и на языке вопроса: объясняй нейроны, веса, активации, " +
            "обратное распространение и обучение.\"}"
        val user = "{\"role\":\"user\",\"content\":\"${escape(question)}\"}"
        val payload = "{\"model\":\"${escape(model)}\",\"messages\":[$system,$user]," +
            "\"temperature\":0.4,\"max_tokens\":500}"

        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = timeoutMs
        connection.readTimeout = timeoutMs
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        connection.setRequestProperty("Authorization", "Bearer $apiKey")
        connection.setRequestProperty("User-Agent", "MutAI/1.0 (educational app)")
        return try {
            connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) throw IOException("HTTP $code: ${body.take(160)}")
            parseContent(body) ?: "Не удалось найти ответ в ответе сервера."
        } finally {
            connection.disconnect()
        }
    }

    private fun parseContent(json: String): String? {
        val regex = Regex("\"content\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"")
        val match = regex.findAll(json).lastOrNull() ?: return null
        return unescape(match.groupValues[1]).trim()
    }

    private fun escape(value: String): String = value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
        .replace("\t", "\\t")

    private fun unescape(value: String): String = value
        .replace("\\n", "\n")
        .replace("\\r", "\r")
        .replace("\\t", "\t")
        .replace("\\\"", "\"")
        .replace("\\\\", "\\")
}
