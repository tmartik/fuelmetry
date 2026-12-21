package org.tmar.fuelmetry.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import org.tmar.fuelmetry.data.database.FuelmetryDatabase
import org.tmar.fuelmetry.settings.VehicleSettings
import org.tmar.fuelmetry.statistics.OdometerResolver
import org.tmar.fuelmetry.statistics.OdometerValidationStatus
import java.text.NumberFormat

@Composable
fun VehicleCard(
    onClick: () -> Unit
) {

    val context = LocalContext.current

    val database = remember(context) {
        FuelmetryDatabase.getInstance(context)
    }

    val eventsFlow = remember(database) {
        database.eventDao().getOdometerEvents()
    }

    val events by eventsFlow.collectAsState(
        initial = emptyList()
    )

    val vehicleEvents = remember(events) {
        events.filter {
            it.vehicleId == null
        }
    }

    val resolvedReadings = remember(vehicleEvents) {
        OdometerResolver.resolve(vehicleEvents)
    }

    val latestValidReading = remember(resolvedReadings) {

        resolvedReadings
            .filter {
                it.status == OdometerValidationStatus.VALID ||
                    it.status == OdometerValidationStatus.UNCONFIRMED
            }
            .mapNotNull {
                it.reading
            }
            .maxWithOrNull(
                compareBy {
                    it.timestamp
                }
            )
    }

    val latestEvent = vehicleEvents.firstOrNull()

    val latestStatus = resolvedReadings
        .firstOrNull {
            it.eventId == latestEvent?.id
        }
        ?.status

    // Fuel level is independent of odometer validation.
    val fuelLevel = remember(vehicleEvents) {

        vehicleEvents.firstNotNullOfOrNull { event ->

            runCatching {

                JSONObject(event.parsedData ?: "")
                    .optDouble("fuel_level")
                    .takeIf {
                        it in 0.0..100.0
                    }

            }.getOrNull()
        }
    }

    val tankCapacity =
        VehicleSettings.getTankCapacity(context)

    val fuelType =
        VehicleSettings.getFuelType(context)

    val remainingFuel =
        if (tankCapacity != null && fuelLevel != null) {
            tankCapacity * fuelLevel / 100.0
        } else {
            null
        }

    val numberFormat = remember {

        NumberFormat.getNumberInstance().apply {
            maximumFractionDigits = 1
        }
    }

    val tankCapacityText =
        tankCapacity?.let {
            "${numberFormat.format(it)} L tank"
        } ?: "Tank capacity not set"

    val fuelTypeText =
        fuelType ?: "Fuel type not set"

    // The parser can read the digits without identifying km or mi.
    val unitlessReading = remember(latestEvent, latestStatus) {
        if (latestStatus != OdometerValidationStatus.INVALID) return@remember null
        runCatching { JSONObject(latestEvent?.parsedData.orEmpty()).optDouble("odometer") }
            .getOrNull()?.takeIf { it.isFinite() && it >= 0 }
    }

    val odometerText =
        unitlessReading?.let { numberFormat.format(it) } ?: latestValidReading?.let {
            "${numberFormat.format(it.distanceKm)} km"
        } ?: "—"

    val fuelLevelText =
        fuelLevel?.let {
            "≈ ${numberFormat.format(it)} %"
        } ?: "—"

    val remainingFuelText =
        remainingFuel?.let {
            " · ≈ ${numberFormat.format(it)} L"
        } ?: ""

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor =
                MaterialTheme.colorScheme.primaryContainer
        )
    ) {

        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement =
                Arrangement.spacedBy(12.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.SpaceBetween,
                verticalAlignment =
                    Alignment.CenterVertically
            ) {

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    Text(
                        text = "Current vehicle",
                        style =
                            MaterialTheme.typography.labelMedium
                    )

                    Text(
                        text = "My car",
                        style =
                            MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "$fuelTypeText · $tankCapacityText",
                        style =
                            MaterialTheme.typography.bodySmall
                    )
                }

                TextButton(
                    onClick = onClick
                ) {
                    Text("Change")
                }
            }

            HorizontalDivider()

            Text(
                text = "Odometer",
                style = MaterialTheme.typography.labelMedium
            )

            Text(
                text = odometerText,
                style =
                    MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            when (latestStatus) {

                OdometerValidationStatus.UNCONFIRMED -> {

                    Text(
                        text = "Latest reading awaiting validation",
                        style =
                            MaterialTheme.typography.bodySmall
                    )
                }

                OdometerValidationStatus.SUSPICIOUS -> {

                    Text(
                        text = "Latest reading is suspicious",
                        style =
                            MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                OdometerValidationStatus.INVALID -> {

                    Text(
                        text = if (unitlessReading != null) "Unit unknown" else "Latest reading is invalid",
                        style =
                            MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                else -> {

                    if (latestValidReading == null) {

                        Text(
                            text = "No validated reading",
                            style =
                                MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.SpaceBetween,
                verticalAlignment =
                    Alignment.CenterVertically
            ) {

                Text(
                    text = "Estimated fuel level",
                    style =
                        MaterialTheme.typography.labelMedium
                )

                Text(
                    text = fuelLevelText + remainingFuelText,
                    style =
                        MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (fuelLevel != null) {

                LinearProgressIndicator(
                    progress = (fuelLevel / 100.0).toFloat(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                )
            }
        }
    }
}
