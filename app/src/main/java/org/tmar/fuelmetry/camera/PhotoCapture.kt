package org.tmar.fuelmetry.camera

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File

@Composable
fun rememberPhotoCapture(
    onPhotoSaved: (File) -> Unit = {},
    onStatus: (String) -> Unit
): () -> Unit {

    val context = LocalContext.current

    var pendingPhotoPath by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->

        val file = pendingPhotoPath?.let { File(it) }

        pendingPhotoPath = null

        if (success && file != null &&
            file.exists() && file.length() > 0
        ) {
            onStatus("Photo saved locally")
            onPhotoSaved(file)

        } else {
            file?.delete()

            onStatus(
                if (success) "Failed to save photo"
                else "Capture cancelled"
            )
        }
    }

    return {
        if (pendingPhotoPath == null) {
            try {
                val file = PhotoStorage.createFile(context)

                pendingPhotoPath = file.absolutePath

                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )

                launcher.launch(uri)

            } catch (e: Exception) {
                pendingPhotoPath?.let {
                    File(it).delete()
                }

                pendingPhotoPath = null

                onStatus("Camera unavailable")
            }
        }
    }
}