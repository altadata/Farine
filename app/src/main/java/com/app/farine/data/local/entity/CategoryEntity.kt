package com.app.farine.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val minFatPct: Double = 0.0,
    val maxFatPct: Double = 100.0,
    val minSweetPct: Double = 0.0,
    val maxSweetPct: Double = 100.0,
    val minSaltPct: Double = 0.0,
    val maxSaltPct: Double = 10.0,
    val minHydrationPct: Double = 0.0,
    val maxHydrationPct: Double = 120.0
)