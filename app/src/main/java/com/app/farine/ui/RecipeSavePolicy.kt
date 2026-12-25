package com.app.farine.ui

object RecipeSavePolicy {
    fun normalizeTitleKey(title: String): String =
        title.trim().replace(Regex("\\s+"), " ").lowercase()

    fun findDuplicateId(
        title: String,
        currentRecipeId: Long?,
        existingRecipes: List<RecipeSummaryUi>
    ): Long? {
        val target = normalizeTitleKey(title)
        if (target.isEmpty()) return null
        return existingRecipes.firstOrNull {
            normalizeTitleKey(it.name) == target && it.id != currentRecipeId
        }?.id
    }

    fun statusOnExplicitSave(currentStatus: String): String = when (currentStatus.trim()) {
        "Borrador", "" -> "Pendiente"
        "Procesada" -> "Procesada"
        else -> "Pendiente"
    }

    fun statusOnAbandonedEdit(currentStatus: String): String =
        if (currentStatus.trim() == "Procesada") "Procesada" else "Borrador"
}