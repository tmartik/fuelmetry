package org.tmar.fuelmetry.data.model

enum class EventType(
    val title: String,
    val symbol: String
) {
    ODOMETER("Odometer", "◴"),
    REFUELING("Refueling", "⛽"),
    FUEL_PRICE("Fuel price", "€"),
    UNKNOWN("Unknown", "?")
}

data class ActivityEvent(
    val type: EventType,
    val timestamp: String,
    val value: String,
    val details: String? = null
)