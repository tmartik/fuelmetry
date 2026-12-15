package org.tmar.fuelmetry.parser

import android.content.Context
import org.tmar.fuelmetry.parser.openai.ImageClassifier
import org.tmar.fuelmetry.parser.openai.OdometerParser
import org.tmar.fuelmetry.parser.openai.PumpParser
import org.tmar.fuelmetry.parser.openai.ReceiptParser
import org.tmar.fuelmetry.parser.openai.OpenAIClient
import java.io.File

object ImageParser {

    suspend fun parse(
        context: Context,
        file: File
    ): ParseResult {

        val imageType = ImageClassifier.classify(
            context,
            file
        )

        val data = when (imageType) {

            "odometer" -> OdometerParser.parse(
                context,
                file
            )

            "pump" -> PumpParser.parse(
                context,
                file
            )

            "receipt" -> ReceiptParser.parse(
                context,
                file
            )

            else -> null
        }

        return ParseResult(
            imageType = imageType,
            data = data?.toString(),
            model = OpenAIClient.MODEL,
            version = "0.5"
        )
    }
}