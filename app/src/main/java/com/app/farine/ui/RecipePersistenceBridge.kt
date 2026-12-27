package com.app.farine.ui

import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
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
        val validation = validateDraftForPersistence(draft)
        if (validation is DraftValidationResult.Invalid) {
            return@withContext Result.failure(IllegalArgumentException(validation.message))
        }
        val cleanTitle = draft.recipeName.trim()
    val parsedPieceCount = draft.pieceCount.trim().toIntOrNull()?.takeIf { it > 0 } ?: 1
    val parsedUnitWeight = parseUnitWeightGrams(draft.unitWeightGrams) ?: 0.0
        val currentId = draft.loadedRecipeId?.takeIf { it > 0L }

        val ingredientRows = draft.ingredients
            .filter { it.name.isNotBlank() }
            .mapIndexed { idx, ing ->
                RecipeIngredientEntity(
                    recipeId = 0L,
                    name = ing.name.trim(),
                    weightGrams = parseFlexibleDouble(ing.amount) ?: 0.0,
                    isFlour = ing.isFlour,
                    sortOrder = idx
                )
            }

        val duplicateId = RecipeSavePolicy.findDuplicateId(cleanTitle, currentId, existingSummaries)
        if (duplicateId != null) {
            return@withContext Result.failure(
                IllegalStateException("Ya existe una receta con el nombre \"$cleanTitle\".")
            )
        }

        val nextStatus = when {
            forceStatus != null -> forceStatus
            isProcessed -> "Procesada"
            else -> RecipeSavePolicy.statusOnExplicitSave(draft.status)
        }
        val sourceType = if (nextStatus == "Procesada") "PROCESSED_RECIPE" else "NEW_RECIPE"

        try {
            val recipeId = db.withTransaction {
                val existingByTitle = dao.findRecipeByNormalizedTitle(cleanTitle)

                if (currentId == null && existingByTitle != null) {
                    throw IllegalStateException("Ya existe una receta con el nombre \"$cleanTitle\".")
                }
                if (currentId != null && existingByTitle != null && existingByTitle.id != currentId) {
                    throw IllegalStateException("Ya existe una receta con el nombre \"$cleanTitle\".")
                }

                val resolvedId = if (currentId == null) {
                    dao.insertRecipe(
                        RecipeEntity(
                            id = 0L,
                            title = cleanTitle,
                            procedureSteps = draft.steps.joinToString("\n") { it.description },
                            aiNotes = draft.notes,
                            sourceType = sourceType,
                        pieceCount = parsedPieceCount,
                        unitWeightGrams = parsedUnitWeight
                    )
                    )
                } else {
                    dao.updateRecipe(
                        RecipeEntity(
                            id = currentId,
                            title = cleanTitle,
                            procedureSteps = draft.steps.joinToString("\n") { it.description },
                            aiNotes = draft.notes,
                            sourceType = sourceType,
                        pieceCount = parsedPieceCount,
                        unitWeightGrams = parsedUnitWeight
                    )
                    )
                    currentId
                }

                dao.deleteIngredientsForRecipe(resolvedId)
                dao.insertIngredients(ingredientRows.map { it.copy(recipeId = resolvedId) })
                resolvedId
            }

            Result.success(recipeId)
        } catch (e: IllegalStateException) {
            Result.failure(e)
        } catch (e: SQLiteConstraintException) {
            Result.failure(
                IllegalStateException("Violacion de restriccion al guardar \"$cleanTitle\".", e)
            )
        }
    }
}
internal fun parsePieceCount(raw: String): Int? =
    raw.trim().toIntOrNull()?.takeIf { it > 0 }

internal fun parseUnitWeightGrams(raw: String): Double? =
    parseFlexibleDouble(raw)?.takeIf { it > 0.0 }
