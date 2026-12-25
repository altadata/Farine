package com.app.farine.ui

import com.app.farine.data.local.entity.RecipeEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class DuplicateRecipesStatsTest {

    private fun recipe(
        id: Long,
        title: String,
        sourceType: String = "NEW_RECIPE"
    ) = RecipeEntity(
        id = id,
        title = title,
        procedureSteps = "",
        aiNotes = "",
        sourceType = sourceType
    )

    @Test
    fun calculateDuplicateStats_groupsByNormalizedTitleIgnoringCaseAndExtraSpaces() {
        val recipes = listOf(
            recipe(id = 1L, title = "Pan pita"),
            recipe(id = 2L, title = "  PAN   PITA  "),
            recipe(id = 3L, title = "pan pita", sourceType = "PROCESSED_RECIPE"),
            recipe(id = 4L, title = "Focaccia"),
            recipe(id = 5L, title = "FOCACCIA   clasica"),
            recipe(id = 6L, title = "focaccia clasica"),
            recipe(id = 7L, title = "   "),
            recipe(id = 8L, title = "Masa madre")
        )

        val stats = recipes.calculateDuplicateStats()

        assertEquals(2, stats.duplicateGroups)
        assertEquals(3, stats.extraDuplicateRows)
    }

    @Test
    fun calculateDuplicateStats_returnsZerosWhenThereAreNoDuplicates() {
        val recipes = listOf(
            recipe(id = 1L, title = "Pan pita"),
            recipe(id = 2L, title = "Focaccia"),
            recipe(id = 3L, title = "Ciabatta")
        )

        val stats = recipes.calculateDuplicateStats()

        assertEquals(0, stats.duplicateGroups)
        assertEquals(0, stats.extraDuplicateRows)
    }
}