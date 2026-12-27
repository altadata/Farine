package com.app.farine.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String = "Panaderia",
    val procedureSteps: String = "",
    val aiNotes: String = "",
    val sourceType: String = "MANUAL",
    val pieceCount: Int = 1,
    val unitWeightGrams: Double = 0.0,
    val lastViewedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)