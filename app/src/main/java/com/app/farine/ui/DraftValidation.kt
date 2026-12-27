package com.app.farine.ui

sealed interface DraftValidationResult {
    data object Valid : DraftValidationResult
    data class Invalid(val field: String, val message: String) : DraftValidationResult
}

fun parseFlexibleDouble(raw: String?): Double? {
    val trimmed = raw?.trim()?.replace(',', '.') ?: return null
    if (trimmed.isEmpty()) return null
    val value = trimmed.toDoubleOrNull() ?: return null
    return if (value.isFinite()) value else null
}

fun validateDraftForPersistence(
    draft: NewRecipeDraftState,
    requireSteps: Boolean = false,
    requireAtLeastOneIngredient: Boolean = false
): DraftValidationResult {
    val cleanTitle = draft.recipeName.trim()
    if (cleanTitle.isEmpty()) {
        return DraftValidationResult.Invalid("recipeName", "El nombre de la receta es obligatorio.")
    }
    if (cleanTitle.length > 140) {
        return DraftValidationResult.Invalid("recipeName", "El nombre no puede superar 140 caracteres.")
    }
    if (requireSteps && draft.steps.none { it.description.isNotBlank() }) {
        return DraftValidationResult.Invalid("steps", "Agrega al menos un paso de preparacion.")
    }
    if (requireAtLeastOneIngredient && draft.ingredients.none { it.name.isNotBlank() }) {
        return DraftValidationResult.Invalid("ingredients", "Agrega al menos un ingrediente.")
    }
    for (ing in draft.ingredients) {
        if (ing.name.isNotBlank() && ing.amount.isNotBlank()) {
            val parsed = parseFlexibleDouble(ing.amount)
                ?: return DraftValidationResult.Invalid("ingredients", "Cantidad invalida en ${ing.name}.")
            if (parsed < 0.0) {
                return DraftValidationResult.Invalid("ingredients", "La cantidad no puede ser negativa.")
            }
        }
    }
    return DraftValidationResult.Valid
}
