package org.tmar.fuelmetry.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.tmar.fuelmetry.data.database.FuelmetryDatabase
import org.tmar.fuelmetry.settings.VehicleSettings
import org.tmar.fuelmetry.statistics.StatisticsCalculator
import java.text.NumberFormat

@Composable
fun OverviewSection() {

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

    val tankCapacity =
        VehicleSettings.getTankCapacity(context)

    val statistics = remember(events, tankCapacity) {

        StatisticsCalculator.calculate(
            events = events,
            tankCapacity = tankCapacity,
            days = 30
        )
    }

    val decimalFormat = NumberFormat
        .getNumberInstance()
        .apply {
            minimumFractionDigits = 1
            maximumFractionDigits = 1
        }

    val integerFormat =
        NumberFormat.getIntegerInstance()

    val currencyFormat = NumberFormat
        .getNumberInstance()
        .apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            Text(
                text = "Overview",
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = "Last 30 days",
                style = MaterialTheme.typography.bodySmall
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            StatisticCard(
                title = "Est. consumption",

                value = statistics.consumption?.let {
                    decimalFormat.format(it)
                } ?: "—",

                unit = "L/100 km",

                modifier = Modifier.weight(1f)
            )

            StatisticCard(
                title = "Fuel costs",

                value = statistics.fuelCosts?.let {
                    "${currencyFormat.format(it)} €"
                } ?: "—",

                unit = "Last 30 days",

                modifier = Modifier.weight(1f)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            StatisticCard(
                title = "Distance",

                value = statistics.distanceKm?.let {
                    integerFormat.format(it)
                } ?: "—",

                unit = "km",

                modifier = Modifier.weight(1f)
            )

            StatisticCard(
                title = "Cost per 100 km",

                value = statistics.costPer100Km?.let {
                    currencyFormat.format(it)
                } ?: "—",

                unit = "€/100 km",

                modifier = Modifier.weight(1f)
            )
        }

        if (statistics.consumption != null) {

            Text(
                text = "Consumption estimated from " +
                        integerFormat.format(
                            statistics.consumptionDistanceKm
                        ) + " km of readings",

                style = MaterialTheme.typography.bodySmall,

                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}