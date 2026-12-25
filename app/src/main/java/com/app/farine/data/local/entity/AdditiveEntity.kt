package com.app.farine.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "additives",
    indices = [Index(value = ["name"], unique = true)]
)
data class AdditiveEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val whoCode: String = "",
    val name: String,
    val function: String = "",
    val recommendations: String = "",
    val minPctPerKg: Double = 0.0,
    val maxPctPerKg: Double = 0.0
)