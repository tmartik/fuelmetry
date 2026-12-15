package org.tmar.fuelmetry.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ConsumptionChart() {

    val values = listOf(
        7.1f, 6.5f, 6.8f,
        5.9f, 6.6f, 6.4f
    )

    val months = listOf(
        "Jul", "Aug", "Sep",
        "Oct", "Nov", "Dec"
    )

    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Fuel consumption",
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = "L/100 km",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(
                modifier = Modifier.height(130.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(24.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("8", "6", "4").forEach {
                        Text(
                            text = it,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(vertical = 8.dp)
                ) {
                    val min = 4f
                    val max = 8f

                    val stepX = size.width / (values.size - 1)

                    // Horizontal grid lines
                    for (i in 0..2) {
                        val y = size.height * i / 2

                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    // Data points
                    val points = values.mapIndexed { index, value ->
                        Offset(
                            x = index * stepX,
                            y = size.height *
                                    (1f - (value - min) / (max - min))
                        )
                    }

                    // Filled area below the line
                    val area = Path().apply {
                        moveTo(points.first().x, size.height)

                        points.forEach {
                            lineTo(it.x, it.y)
                        }

                        lineTo(points.last().x, size.height)
                        close()
                    }

                    drawPath(
                        path = area,
                        color = lineColor.copy(alpha = 0.1f)
                    )

                    // Consumption line
                    points.zipWithNext().forEach { (start, end) ->
                        drawLine(
                            color = lineColor,
                            start = start,
                            end = end,
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Data point markers
                    points.forEach { point ->
                        drawCircle(
                            color = lineColor,
                            radius = 3.dp.toPx(),
                            center = point
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                months.forEach { month ->
                    Text(
                        text = month,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}