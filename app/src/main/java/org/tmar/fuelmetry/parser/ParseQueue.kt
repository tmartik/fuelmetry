package org.tmar.fuelmetry.parser

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf

object ParseQueue {

    private fun workName(eventId: Long) = "parse_event_$eventId"

    fun observe(context: Context, eventId: Long) =
        WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(workName(eventId))

    fun enqueue(
        context: Context,
        eventId: Long,
        reparse: Boolean = false
    ) {

        val request =
            OneTimeWorkRequestBuilder<ImageParseWorker>()
                .setInputData(
                    workDataOf("eventId" to eventId, "reparse" to reparse)
                )
                .addTag("image_parsing")
                .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(
                workName(eventId),
                ExistingWorkPolicy.KEEP,
                request
            )
    }
}
