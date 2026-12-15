package org.tmar.fuelmetry.parser

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf

object ParseQueue {

    fun enqueue(
        context: Context,
        eventId: Long
    ) {

        val request =
            OneTimeWorkRequestBuilder<ImageParseWorker>()
                .setInputData(
                    workDataOf("eventId" to eventId)
                )
                .addTag("image_parsing")
                .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(
                "parse_event_$eventId",
                ExistingWorkPolicy.KEEP,
                request
            )
    }
}