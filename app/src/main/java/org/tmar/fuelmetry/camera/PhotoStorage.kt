package org.tmar.fuelmetry.camera

import android.content.Context
import java.io.File
import java.util.UUID

object PhotoStorage {

    private fun getDirectory(context: Context): File {
        val directory = File(context.filesDir, "images")

        check(directory.isDirectory || directory.mkdirs()) {
            "Failed to create image directory"
        }

        return directory
    }

    fun createFile(context: Context): File {
        val directory = getDirectory(context)

        val filename =
            "${System.currentTimeMillis()}_${UUID.randomUUID()}.jpg"

        return File(directory, filename).apply {
            check(createNewFile())
        }
    }

    fun getImages(context: Context): List<File> {
        return getDirectory(context)
            .listFiles()
            .orEmpty()
            .filter {
                it.isFile &&
                        it.extension.equals("jpg", ignoreCase = true) &&
                        it.length() > 0
            }
            .sortedByDescending { it.name }
    }

    fun deleteImage(file: File): Boolean {
        return file.delete()
    }
}