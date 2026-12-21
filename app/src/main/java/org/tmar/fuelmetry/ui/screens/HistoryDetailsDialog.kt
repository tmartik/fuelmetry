package org.tmar.fuelmetry.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.json.JSONObject
import org.tmar.fuelmetry.data.database.entity.EventEntity
import org.tmar.fuelmetry.parser.ParseQueue
import androidx.work.WorkInfo

@Composable
internal fun HistoryDetailsDialog(event: EventEntity, onDismiss: () -> Unit) {
    var expanded by remember(event.id) { mutableStateOf(false) }
    val context = LocalContext.current
    val jobs by remember(context, event.id) {
        ParseQueue.observe(context, event.id)
    }.collectAsState(initial = null)
    val busy = jobs?.any { !it.state.isFinished } == true
    val failed = jobs?.firstOrNull { it.state == WorkInfo.State.FAILED }
    val photo by produceState<Result<Bitmap>?>(null, event.imageName) {
        value = withContext(Dispatchers.IO) {
            try {
                Result.success(loadPreview(File(context.filesDir, "images/${event.imageName}")))
            } catch (error: IOException) {
                Result.failure(error)
            }
        }
    }
    val fields = remember(event.parsedData) {
        event.parsedData?.let { raw ->
            runCatching {
                val data = JSONObject(raw)
                data.keys().asSequence().map { key ->
                    val label = key.replace('_', ' ').replaceFirstChar { it.uppercase() }
                    val value = if (data.isNull(key)) "—" else data.get(key).toString()
                    "$label: $value"
                }.toList()
            }.getOrElse { listOf(raw) }
        }.orEmpty().filter { it.isNotBlank() }
    }
    val bitmap = photo?.getOrNull()
    if (expanded && bitmap != null) {
        ZoomablePhoto(bitmap) { expanded = false }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Event #${event.id}")
                val message = when {
                    busy -> "Parsing image…"
                    failed?.outputData?.getBoolean("missingApiKey", false) == true ->
                        "Add an API key in Settings and try again."
                    failed != null && event.parsedData != null ->
                        "Parsing failed. Previous data kept."
                    failed != null -> "Parsing failed. Please try again."
                    else -> null
                }
                if (message != null) Text(message, style = MaterialTheme.typography.bodyMedium)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when {
                    photo == null -> CircularProgressIndicator()
                    bitmap == null -> Text("Photo unavailable")
                    else -> Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Photo for event #${event.id}",
                        modifier = Modifier.fillMaxWidth()
                            .clickable(onClickLabel = "Enlarge photo") { expanded = true }
                            .aspectRatio(bitmap.width.toFloat() / bitmap.height)
                    )
                }
                Text("Parsed data", style = MaterialTheme.typography.titleMedium)
                if (fields.isEmpty()) Text("No parsed data available")
                fields.forEach { Text(it) }
            }
        },
        dismissButton = {
            TextButton(
                enabled = bitmap != null && jobs != null && !busy,
                onClick = { ParseQueue.enqueue(context, event.id, reparse = true) }
            ) { Text("Parse again") }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

private fun loadPreview(file: File): Bitmap {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, options)
    options.inJustDecodeBounds = false
    options.inSampleSize = 1
    while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > 2048) {
        options.inSampleSize *= 2
    }
    val bitmap = BitmapFactory.decodeFile(file.path, options) ?: throw IOException("Invalid photo")
    val degrees = when (ExifInterface(file.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> return bitmap
    }
    val rotation = Matrix().apply { postRotate(degrees) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, rotation, true)
}

@Composable
private fun ZoomablePhoto(bitmap: Bitmap, onDismiss: () -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Captured photo",
                modifier = Modifier.fillMaxSize()
                    .pointerInput(bitmap) {
                        val fit = minOf(
                            size.width.toFloat() / bitmap.width,
                            size.height.toFloat() / bitmap.height
                        )
                        detectTransformGestures { centroid, pan, zoom, _ ->
                            val next = (scale * zoom).coerceIn(1f, 6f)
                            val focus = centroid - Offset(size.width / 2f, size.height / 2f)
                            val target = focus + (offset - focus) * (next / scale) + pan
                            val maxX = (bitmap.width * fit * next - size.width).coerceAtLeast(0f) / 2
                            val maxY = (bitmap.height * fit * next - size.height).coerceAtLeast(0f) / 2
                            offset = Offset(
                                target.x.coerceIn(-maxX, maxX),
                                target.y.coerceIn(-maxY, maxY)
                            )
                            scale = next
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = {
                            scale = if (scale > 1f) 1f else 2f
                            offset = Offset.Zero
                        })
                    }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
            )
            FilledTonalButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
            ) { Text("Close") }
        }
    }
}
