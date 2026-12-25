package com.app.farine.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "production_batches")
data class ProductionBatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceRecipeId: Long,
    val batchCode: String,
    val startDateMillis: Long,
    val unitCount: Int,
    val unitWeightGrams: Double,
    val moldUsed: String = "",
    val stepTimes: String = "",
    val processDescription: String = "",
    val bakingStages: String = "",
    val finalResultComment: String = ""
)