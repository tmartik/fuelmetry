package org.tmar.fuelmetry.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun CaptureCard(
    onCapture: () -> Unit
) {
    Button(
        onClick = onCapture,
        modifier = Modifier
            .fillMaxWidth()
            .height(124.dp),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CameraSymbol()

            Text(
                text = "Take photo",
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = "Automatically capture vehicle data",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun CameraSymbol() {

    val color = MaterialTheme.colorScheme.onPrimary

    Canvas(
        modifier = Modifier.size(36.dp)
    ) {
        val stroke = 2.dp.toPx()

        val body = Path().apply {
            moveTo(size.width * 0.1f, size.height * 0.25f)
            lineTo(size.width * 0.3f, size.height * 0.25f)
            lineTo(size.width * 0.38f, size.height * 0.12f)
            lineTo(size.width * 0.62f, size.height * 0.12f)
            lineTo(size.width * 0.7f, size.height * 0.25f)
            lineTo(size.width * 0.9f, size.height * 0.25f)
            lineTo(size.width * 0.9f, size.height * 0.85f)
            lineTo(size.width * 0.1f, size.height * 0.85f)
            close()
        }

        drawPath(
            path = body,
            color = color,
            style = Stroke(width = stroke)
        )

        drawCircle(
            color = color,
            radius = size.width * 0.2f,
            center = Offset(
                size.width * 0.5f,
                size.height * 0.55f
            ),
            style = Stroke(width = stroke)
        )
    }
}

@Composable
fun CaptureStatus(
    status: String,
    gpsEnabled: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (gpsEnabled) {
                "Location permitted"
            } else {
                "Location not permitted"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = status,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary
        )
    }
}