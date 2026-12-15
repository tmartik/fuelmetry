package org.tmar.fuelmetry.parser.openai

import android.content.Context
import org.json.JSONObject
import org.tmar.fuelmetry.settings.ApiKeyStorage
import java.io.File

object PumpParser {

    suspend fun parse(
        context: Context,
        file: File
    ): JSONObject {

        val apiKey = ApiKeyStorage.get(context)
            ?: throw IllegalStateException(
                "OpenAI API key is not configured"
            )

        val prompt = context.assets
            .open("prompts/parsePump.txt")
            .bufferedReader()
            .use {
                it.readText()
            }

        val result = OpenAIClient.analyzeImage(
            apiKey = apiKey,
            file = file,
            prompt = prompt,
            detail = "high"
        )

        return validate(result)
    }

    private fun validate(result: JSONObject): JSONObject {

        val fuel = (result.opt("fuel") as? String)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

        return JSONObject()

            .put(
                "fuel",
                fuel ?: JSONObject.NULL
            )

            .put(
                "amount",
                validateNumber(result.opt("amount"))
            )

            .put(
                "price_per_liter",
                validateNumber(result.opt("price_per_liter"))
            )

            .put(
                "total",
                validateNumber(result.opt("total"))
            )
    }

    private fun validateNumber(value: Any?): Any {

        return if (
            value is Number &&
            value.toDouble().isFinite() &&
            value.toDouble() >= 0
        ) {
            value
        } else {
            JSONObject.NULL
        }
    }
}