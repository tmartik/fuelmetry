package org.tmar.fuelmetry.parser.openai

import android.content.Context
import org.json.JSONObject
import org.tmar.fuelmetry.settings.ApiKeyStorage
import java.io.File

object ReceiptParser {

    suspend fun parse(
        context: Context,
        file: File
    ): JSONObject {

        val apiKey = ApiKeyStorage.get(context)
            ?: throw IllegalStateException(
                "OpenAI API key is not configured"
            )

        val prompt = context.assets
            .open("prompts/parseReceipt.txt")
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

        val currency = (result.opt("currency") as? String)
            ?.trim()
            ?.takeIf {
                it.matches(Regex("[A-Z]{3}"))
            }

        return JSONObject()

            .put(
                "timestamp",
                validateString(result.opt("timestamp"))
            )

            .put(
                "fuel",
                validateString(result.opt("fuel"))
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

            .put(
                "currency",
                currency ?: JSONObject.NULL
            )
    }

    private fun validateString(value: Any?): Any {

        return (value as? String)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: JSONObject.NULL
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