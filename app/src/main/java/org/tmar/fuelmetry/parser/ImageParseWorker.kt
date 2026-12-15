package org.tmar.fuelmetry.parser

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import org.tmar.fuelmetry.data.database.FuelmetryDatabase
import org.tmar.fuelmetry.settings.ApiKeyStorage

class ImageParseWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result =
        withContext(Dispatchers.IO) {

            val eventId = inputData.getLong("eventId", -1L)

            if (eventId == -1L) {
                return@withContext Result.failure()
            }

            val dao = FuelmetryDatabase
                .getInstance(applicationContext)
                .eventDao()

            val event = dao.getById(eventId)
                ?: return@withContext Result.failure()

            if (ApiKeyStorage.get(applicationContext).isNullOrBlank()) {
                dao.update(
                    event.copy(
                        processingStatus = "WAITING_FOR_API_KEY"
                    )
                )

                return@withContext Result.success()
            }

            if (event.processingStatus == "COMPLETED") {
                return@withContext Result.success()
            }

            try {

                dao.update(
                    event.copy(
                        processingStatus = "PROCESSING"
                    )
                )

                val file = File(
                    applicationContext.filesDir,
                    "images/${event.imageName}"
                )

                val parsed = ImageParser.parse(
                    applicationContext,
                    file
                )


                dao.update(
                    event.copy(
                        imageType = parsed.imageType,
                        parsedData = parsed.data,
                        parserModel = parsed.model,
                        parserVersion = parsed.version,
                        parsedAt = System.currentTimeMillis(),
                        processingStatus = if (parsed.data != null) {
                            "COMPLETED"
                        } else {
                            "CLASSIFIED"
                        }
                    )
                )

                Log.d(
                    "Fuelmetry",
                    "Processed event: $eventId"
                )

                Result.success()

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                Log.e(
                    "Fuelmetry",
                    "Parsing failed: $eventId",
                    e
                )

                dao.update(
                    event.copy(
                        processingStatus = "FAILED"
                    )
                )

                Result.failure()
            }
        }
}