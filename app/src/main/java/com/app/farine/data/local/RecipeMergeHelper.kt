package com.app.farine.data.local

import androidx.room.withTransaction
import com.app.farine.data.local.entity.RecipeEntity
import com.app.farine.data.local.entity.RecipeIngredientEntity
import com.app.farine.ui.RecipeSavePolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class MergeReport(
    val groupsMerged: Int,
    val recipesRemoved: Int,
    val ingredientsReassigned: Int
)

object RecipeMergeHelper {

    suspend fun mergeDuplicatesByNormalizedTitle(
        db: AppDatabase,
        preferredCanonicalId: Long? = null
    ): MergeReport = withContext(Dispatchers.IO) {
        val dao = db.recipeDao()

        db.withTransaction {
            val allRecipes = dao.getAllRecipesOrdered()
            val groups = allRecipes
                .groupBy { RecipeSavePolicy.normalizeTitleKey(it.title) }
                .filter { (key, list) -> key.isNotEmpty() && list.size > 1 }

            if (groups.isEmpty()) {
                return@withTransaction MergeReport(0, 0, 0)
            }

            var groupsMerged = 0
            var recipesRemoved = 0
            var ingredientsReassigned = 0

            for ((_, group) in groups) {
                val canonical = pickCanonical(group, preferredCanonicalId)
                val duplicates = group.filter { it.id != canonical.id }
                if (duplicates.isEmpty()) continue

                val existingCanonicalIngredients = dao.getIngredientsForRecipe(canonical.id).toMutableList()
                val seenKeys = existingCanonicalIngredients
                    .map { "${it.name.trim().lowercase()}|${it.sortOrder}" }
                    .toMutableSet()

                var nextSortOrder = (existingCanonicalIngredients.maxOfOrNull { it.sortOrder } ?: -1) + 1

                for (dup in duplicates) {
                    val dupIngredients = dao.getIngredientsForRecipe(dup.id)
                    val toInsert = mutableListOf<RecipeIngredientEntity>()

                    for (ing in dupIngredients) {
                        val key = "${ing.name.trim().lowercase()}|${ing.sortOrder}"
                        if (key !in seenKeys) {
                            seenKeys.add(key)
                            toInsert.add(
                                ing.copy(
                                    id = 0L,
                                    recipeId = canonical.id,
                                    sortOrder = nextSortOrder++
                                )
                            )
                        }
                    }

                    if (toInsert.isNotEmpty()) {
                        dao.insertIngredients(toInsert)
                        ingredientsReassigned += toInsert.size
                    }

                    dao.deleteIngredientsForRecipe(dup.id)
                    recipesRemoved += dao.deleteRecipeById(dup.id)
                }

                val anyProcessed = group.any { it.sourceType == "PROCESSED_RECIPE" }
                if (anyProcessed && canonical.sourceType != "PROCESSED_RECIPE") {
                    dao.updateRecipeSourceType(canonical.id, "PROCESSED_RECIPE")
                }

                groupsMerged++
            }

            MergeReport(
                groupsMerged = groupsMerged,
                recipesRemoved = recipesRemoved,
                ingredientsReassigned = ingredientsReassigned
            )
        }
    }

    private fun pickCanonical(
        group: List<RecipeEntity>,
        preferredCanonicalId: Long?
    ): RecipeEntity {
        if (preferredCanonicalId != null) {
            group.firstOrNull { it.id == preferredCanonicalId }?.let { return it }
        }
        return group.sortedWith(
            compareByDescending<RecipeEntity> { it.sourceType == "PROCESSED_RECIPE" }
                .thenBy { it.id }
        ).first()
    }
}