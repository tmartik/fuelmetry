package org.tmar.fuelmetry.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.tmar.fuelmetry.data.database.FuelmetryDatabase
import org.tmar.fuelmetry.data.database.entity.EventEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONObject
import java.text.NumberFormat



@Composable
fun HistoryScreen() {

    val context = LocalContext.current

    val database = remember(context) {
        FuelmetryDatabase.getInstance(context)
    }

    val eventsFlow = remember(database) {
        database.eventDao().getAll()
    }

    val events by eventsFlow.collectAsState(
        initial = emptyList()
    )

    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    selectedId?.let { id ->
        events.firstOrNull { it.id == id }?.let { event ->
            HistoryDetailsDialog(event) { selectedId = null }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Event history",
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = "${events.size} events",
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (events.isEmpty()) {

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No events yet",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

        } else {

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = events,
                    key = { it.id }
                ) { event ->
                    HistoryEventCard(event) { selectedId = event.id }
                }
            }
        }
    }
}

@Composable
private fun HistoryEventCard(event: EventEntity, onClick: () -> Unit) {

    val date = remember(event.capturedAt) {
        SimpleDateFormat(
            "dd.MM.yyyy HH:mm:ss",
            Locale.getDefault()
        ).format(Date(event.capturedAt))
    }

    val title = when (event.imageType) {
        "odometer" -> "Odometer"
        "receipt" -> "Refuelling (receipt)"
        "pump" -> "Refuelling (pump)"
        "sign" -> "Fuel price"
        "unknown" -> "Unknown image"
        else -> "Captured image"
    }

    val status = when (event.processingStatus) {
        "PENDING" -> "Pending"
        "PROCESSING" -> "Processing"
        "COMPLETED" -> "Completed"
        "FAILED" -> "Failed"
        "CLASSIFIED" -> "Classified"
        "WAITING_FOR_API_KEY" -> "Waiting for API key"
        else -> event.processingStatus
    }

    val parsedData = remember(event.parsedData) {
        event.parsedData?.let {
            runCatching {
                JSONObject(it)
            }.getOrNull()
        }
    }

    val receiptTimestamp = if (event.imageType == "receipt") {

        (parsedData?.opt("timestamp") as? String)?.let { timestamp ->

            runCatching {

                val isoFormat = SimpleDateFormat(
                    "yyyy-MM-dd'T'HH:mm:ss",
                    Locale.ROOT
                ).apply {
                    isLenient = false
                }

                val parsedDate = isoFormat.parse(timestamp)

                parsedDate?.let {
                    SimpleDateFormat(
                        "dd.MM.yyyy HH:mm:ss",
                        Locale.getDefault()
                    ).format(it)
                }

            }.getOrNull()
        }

    } else {
        null
    }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor =
                MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = status,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = receiptTimestamp ?: date,
                style = MaterialTheme.typography.bodyMedium
            )

            if (event.imageType == "odometer" && parsedData != null) {
                OdometerDataRow(parsedData)
            }

            if (
                event.imageType in setOf("pump", "receipt") &&
                parsedData != null
            ) {
                RefuelingDataRow(parsedData)
            }

            Text(
                text = "Event #${event.id}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OdometerDataRow(data: JSONObject) {

    val odometer = data.optDouble("odometer")
        .takeIf { it.isFinite() && it >= 0 }

    val unit = data.optString("unit")
        .takeIf { it == "km" || it == "mi" }

    val fuelLevel = data.optDouble("fuel_level")
        .takeIf { it in 0.0..100.0 }

    val numberFormat = NumberFormat
        .getNumberInstance()
        .apply {
            maximumFractionDigits = 1
        }

    val odometerText = odometer?.let {
        listOfNotNull(
            numberFormat.format(it),
            unit
        ).joinToString(" ")
    } ?: "—"

    val fuelLevelText = fuelLevel?.let {
        "${numberFormat.format(it)} %"
    } ?: "—"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {

        Text(
            text = "◴ $odometerText",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "⛽ $fuelLevelText",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun RefuelingDataRow(data: JSONObject) {

    val amount = data.optDouble("amount")
        .takeIf { it.isFinite() && it >= 0 }

    val pricePerLiter = data.optDouble("price_per_liter")
        .takeIf { it.isFinite() && it >= 0 }

    val total = data.optDouble("total")
        .takeIf { it.isFinite() && it >= 0 }

    val fuel = (data.opt("fuel") as? String)
        ?.takeIf { it.isNotBlank() }

    val timestamp = (data.opt("timestamp") as? String)
        ?.takeIf { it.isNotBlank() }

    val currency = (data.opt("currency") as? String)
        ?.takeIf { it.isNotBlank() }

    val currencySymbol = when (currency) {
        "EUR" -> "€"
        "USD" -> "$"
        "GBP" -> "£"
        else -> currency ?: ""
    }

    val decimalFormat = NumberFormat
        .getNumberInstance()
        .apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }

    val priceFormat = NumberFormat
        .getNumberInstance()
        .apply {
            minimumFractionDigits = 3
            maximumFractionDigits = 3
        }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                text = total?.let {
                    "${decimalFormat.format(it)} $currencySymbol"
                        .trim()
                } ?: "—",

                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = amount?.let {
                    "${decimalFormat.format(it)} L"
                } ?: "—",

                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Text(
            text = listOfNotNull(
                fuel,
                pricePerLiter?.let {
                    "${priceFormat.format(it)} $currencySymbol/L"
                        .trim()
                }
            ).joinToString(" · ").ifEmpty { "—" },

            style = MaterialTheme.typography.bodyMedium
        )
    }
}
