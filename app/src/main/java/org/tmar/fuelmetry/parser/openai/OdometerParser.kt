package org.tmar.fuelmetry.parser.openai

import android.content.Context
import org.json.JSONObject
import org.tmar.fuelmetry.settings.ApiKeyStorage
import java.io.File

object OdometerParser {

    suspend fun parse(
        context: Context,
        file: File
    ): JSONObject {

        val apiKey = ApiKeyStorage.get(context)
            ?: throw IllegalStateException(
                "OpenAI API key is not configured"
            )

        val prompt = context.assets
            .open("prompts/parseOdometer.txt")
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

        val odometer = result.opt("odometer")
        val unit = result.optString("unit")
        val fuelLevel = result.opt("fuel_level")

        return JSONObject()

            .put(
                "odometer",
                if (
                    odometer is Number &&
                    odometer.toDouble().isFinite() &&
                    odometer.toDouble() >= 0
                ) {
                    odometer
                } else {
                    JSONObject.NULL
                }
            )

            .put(
                "unit",
                if (unit in setOf("km", "mi")) {
                    unit
                } else {
                    JSONObject.NULL
                }
            )

            .put(
                "fuel_level",
                if (
                    fuelLevel is Number &&
                    fuelLevel.toDouble() in 0.0..100.0
                ) {
                    fuelLevel
                } else {
                    JSONObject.NULL
                }
            )
    }
}