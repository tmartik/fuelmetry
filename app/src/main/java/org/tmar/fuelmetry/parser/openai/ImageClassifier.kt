package org.tmar.fuelmetry.parser.openai

import android.content.Context
import org.tmar.fuelmetry.settings.ApiKeyStorage
import java.io.File

object ImageClassifier {

    private val supportedTypes = setOf(
        "odometer",
        "pump",
        "receipt",
        "sign",
        "unknown"
    )

    suspend fun classify(
        context: Context,
        file: File
    ): String {

        val apiKey = ApiKeyStorage.get(context)
            ?: throw IllegalStateException(
                "OpenAI API key is not configured"
            )

        val prompt = context.assets
            .open("prompts/classifyImage.txt")
            .bufferedReader()
            .use {
                it.readText()
            }

        val result = OpenAIClient.analyzeImage(
            apiKey = apiKey,
            file = file,
            prompt = prompt,
            detail = "low"
        )

        val imageType = result.getString("image_type")

        require(imageType in supportedTypes) {
            "Invalid image type returned by OpenAI"
        }

        return imageType
    }
}