package org.tmar.fuelmetry.parser.openai

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object OpenAIClient {

    private const val API_URL =
        "https://api.openai.com/v1/responses"

    const val MODEL = "gpt-4.1-mini"

    suspend fun analyzeImage(
        apiKey: String,
        file: File,
        prompt: String,
        detail: String = "high",
        model: String = MODEL
    ): JSONObject = withContext(Dispatchers.IO) {

        require(apiKey.isNotBlank()) {
            "OpenAI API key is missing"
        }

        require(file.isFile && file.length() > 0) {
            "Image file not found or empty"
        }

        val image = Base64.encodeToString(
            file.readBytes(),
            Base64.NO_WRAP
        )

        val content = JSONArray()
            .put(
                JSONObject()
                    .put("type", "input_text")
                    .put("text", prompt)
            )
            .put(
                JSONObject()
                    .put("type", "input_image")
                    .put(
                        "image_url",
                        "data:image/jpeg;base64,$image"
                    )
                    .put("detail", detail)
            )

        val input = JSONArray()
            .put(
                JSONObject()
                    .put("role", "user")
                    .put("content", content)
            )

        val body = JSONObject()
            .put("model", model)
            .put("store", false)
            .put("input", input)
            .put(
                "text",
                JSONObject().put(
                    "format",
                    JSONObject().put(
                        "type",
                        "json_object"
                    )
                )
            )

        val connection = URL(API_URL)
            .openConnection() as HttpURLConnection

        try {

            connection.requestMethod = "POST"
            connection.connectTimeout = 15000
            connection.readTimeout = 60000
            connection.doOutput = true
            connection.instanceFollowRedirects = false

            connection.setRequestProperty(
                "Authorization",
                "Bearer $apiKey"
            )

            connection.setRequestProperty(
                "Content-Type",
                "application/json"
            )

            connection.outputStream.use { stream ->
                stream.write(
                    body.toString().toByteArray(Charsets.UTF_8)
                )
            }

            val statusCode = connection.responseCode

            if (statusCode !in 200..299) {
                throw OpenAIException(statusCode)
            }

            val response = connection.inputStream
                .bufferedReader(Charsets.UTF_8)
                .use {
                    it.readText()
                }

            val json = JSONObject(response)

            check(json.optString("status") == "completed") {
                "OpenAI response was not completed"
            }

            val outputText = extractOutputText(json)

            JSONObject(outputText)

        } finally {

            connection.disconnect()
        }
    }

    private fun extractOutputText(
        response: JSONObject
    ): String {

        val output = response.getJSONArray("output")

        for (i in 0 until output.length()) {

            val item = output.getJSONObject(i)

            if (item.optString("type") != "message") {
                continue
            }

            val content = item.getJSONArray("content")

            for (j in 0 until content.length()) {

                val part = content.getJSONObject(j)

                if (part.optString("type") == "output_text") {
                    return part.getString("text")
                }
            }
        }

        throw IllegalStateException(
            "OpenAI response contains no output text"
        )
    }
}

class OpenAIException(
    val statusCode: Int
) : Exception("OpenAI API error: HTTP $statusCode")