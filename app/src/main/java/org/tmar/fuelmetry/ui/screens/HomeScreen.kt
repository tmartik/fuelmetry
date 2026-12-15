package org.tmar.fuelmetry.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.tmar.fuelmetry.ui.components.*
import org.tmar.fuelmetry.data.sampleEvents

@Composable
fun HomeScreen(
    captureStatus: String,
    gpsEnabled: Boolean,
    onCapture: () -> Unit,
    onHistory: () -> Unit,
    onVehicles: () -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),

        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        VehicleCard(
            onClick = onVehicles
        )

        CaptureCard(
            onCapture = onCapture
        )

        CaptureStatus(
            status = captureStatus,
            gpsEnabled = gpsEnabled
        )

        OverviewSection()

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                text = "Recent activity",
                style = MaterialTheme.typography.titleMedium
            )

            TextButton(
                onClick = onHistory
            ) {
                Text("View all")
            }
        }

        sampleEvents.take(3).forEach {
            EventCard(it)
        }
    }
}