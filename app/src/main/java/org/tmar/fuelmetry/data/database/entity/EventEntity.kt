package org.tmar.fuelmetry.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index

@Entity(
    tableName = "events",
    indices = [
        Index(value = ["imageName"], unique = true)
    ]
)
data class EventEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val vehicleId: Long? = null,

    val capturedAt: Long,

    val imageName: String,

    val latitude: Double? = null,

    val longitude: Double? = null,

    val imageType: String? = null,

    val parsedData: String? = null,

    val parserModel: String? = null,

    val parserVersion: String? = null,

    val parsedAt: Long? = null,

    val processingStatus: String = "PENDING"
)