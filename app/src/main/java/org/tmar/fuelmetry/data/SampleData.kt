package org.tmar.fuelmetry.data

import org.tmar.fuelmetry.data.model.*

val sampleEvents = listOf(
    ActivityEvent(
        EventType.ODOMETER,
        "Today · 19:28",
        "187 456 km",
        "Fuel level: 75%"
    ),
    ActivityEvent(
        EventType.REFUELING,
        "Today · 19:25",
        "€50.00",
        "28.42 L · €1.759/L"
    ),
    ActivityEvent(
        EventType.FUEL_PRICE,
        "Today · 19:24",
        "€1.759/L",
        "95 E10"
    ),
    ActivityEvent(
        EventType.ODOMETER,
        "7 Dec · 14:32",
        "186 912 km",
        "Fuel level: 40%"
    )
)