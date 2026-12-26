package com.app.farine.ui

import android.database.sqlite.SQLiteConstraintException
import com.app.farine.data.local.AppDatabase
import com.app.farine.data.local.entity.RecipeEntity
import com.app.farine.data.local.entity.RecipeIngredientEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object RecipePersistenceBridge {
    suspend fun persist(
        db: AppDatabase,
        draft: NewRecipeDraftState,
        existingSummaries: List<RecipeSummaryUi>,
        forceStatus: String? = null,
        isProcessed: Boolean = false
    ): Result<Long> = withContext(Dispatchers.IO) {
        val dao = db.recipeDao()
        val cleanTitle = draft.recipeName.trim().ifEmpty { "Receta sin titulo" }
        val currentId = draft.loadedRecipeId?.takeIf { it > 0L }

        val duplicateId = RecipeSavePolicy.findDuplicateId(cleanTitle, currentId, existingSummaries)
        if (duplicateId != null) {
            return@withContext Result.failure(
                IllegalStateException("Ya existe una receta con el nombre \"$cleanTitle\".")
            )
        }

        val resolvedId = currentId ?: dao.findRecipeByNormalizedTitle(cleanTitle)?.id

        val nextStatus = when {
            forceStatus != null -> forceStatus
            isProcessed -> "Procesada"
            else -> RecipeSavePolicy.statusOnExplicitSave(draft.status)
        }
        val sourceType = if (nextStatus == "Procesada") "PROCESSED_RECIPE" else "NEW_RECIPE"

        try {
            val recipeId = if (resolvedId == null) {
                dao.insertRecipe(
                    RecipeEntity(
                        id = 0L,
                        title = cleanTitle,
                        procedureSteps = draft.steps.joinToString("\n") { it.description },
                        aiNotes = draft.notes,
                        sourceType = sourceType
                    )
                )
            } else {
                dao.updateRecipe(
                    RecipeEntity(
                        id = resolvedId,
                        title = cleanTitle,
                        procedureSteps = draft.steps.joinToString("\n") { it.description },
                        aiNotes = draft.notes,
                        sourceType = sourceType
                    )
                )
                resolvedId
            }

            dao.deleteIngredientsForRecipe(recipeId)
            val rows = draft.ingredients
                .filter { it.name.isNotBlank() }
                .mapIndexed { idx, ing ->
                    RecipeIngredientEntity(
                        recipeId = recipeId,
                        name = ing.name.trim(),
                        weightGrams = ing.amount.toDoubleOrNull() ?: 0.0,
                        isFlour = ing.isFlour,
                        sortOrder = idx
                    )
                }
            if (rows.isNotEmpty()) {
                dao.insertIngredients(rows)
            }
            Result.success(recipeId)
        } catch (e: SQLiteConstraintException) {
            Result.failure(
                IllegalStateException("Violacion de restriccion al guardar \"$cleanTitle\".", e)
            )
        }
    }
}
