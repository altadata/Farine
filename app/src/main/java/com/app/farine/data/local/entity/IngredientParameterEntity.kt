package com.app.farine.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "ingredient_parameters",
    indices = [Index(value = ["normalizedName"], unique = true)]
)
data class IngredientParameterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val normalizedName: String,
    val liquidPct: Double = 0.0,
    val sweetPct: Double = 0.0,
    val saltPct: Double = 0.0,
    val fatPct: Double = 0.0,
    val isDry: Boolean = false,
    val useDecimals: Boolean = false
)