package com.app.farine.ui

import com.app.farine.data.local.entity.RecipeEntity

data class DuplicateRecipesStats(
    val duplicateGroups: Int = 0,
    val extraDuplicateRows: Int = 0
)

fun List<RecipeEntity>.calculateDuplicateStats(): DuplicateRecipesStats {
    val grouped = this
        .mapNotNull { recipe ->
            val key = RecipeSavePolicy.normalizeTitleKey(recipe.title)
            if (key.isEmpty()) null else key to recipe
        }
        .groupBy(keySelector = { it.first }, valueTransform = { it.second })
        .filterValues { it.size > 1 }

    val extraRows = grouped.values.sumOf { group -> group.size - 1 }
    return DuplicateRecipesStats(
        duplicateGroups = grouped.size,
        extraDuplicateRows = extraRows
    )
}