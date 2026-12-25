package com.app.farine.domain.calculator

import com.app.farine.data.local.entity.IngredientParameterEntity
import com.app.farine.data.local.entity.RecipeIngredientEntity
import kotlin.math.round

data class FormulationMetrics(
    val totalDoughWeightGrams: Double,
    val totalFlourGrams: Double,
    val hydrationPct: Double,
    val sweetnessPct: Double,
    val saltinessPct: Double,
    val fatPct: Double,
    val bakerPercentages: Map<String, Double>
)

data class ScaledIngredient(
    val name: String,
    val scaledWeightGrams: Double,
    val bakerPercent: Double,
    val useDecimals: Boolean
)

object FormulationCalculator {
    fun normalizeName(raw: String): String = raw.trim().lowercase()

    fun calculateMetrics(
        ingredients: List<RecipeIngredientEntity>,
        parameters: List<IngredientParameterEntity>
    ): FormulationMetrics {
        val paramMap = parameters.associateBy { it.normalizedName }
        val totalDough = ingredients.sumOf { it.weightGrams }
        val totalFlour = ingredients.filter { it.isFlour }.sumOf { it.weightGrams }

        var totalLiquid = 0.0
        var totalSweet = 0.0
        var totalSalt = 0.0
        var totalFat = 0.0
        var totalDryBase = 0.0

        val bakerPctMap = mutableMapOf<String, Double>()

        for (ing in ingredients) {
            val bPct = if (totalFlour > 0.0) (ing.weightGrams / totalFlour) * 100.0 else 0.0
            bakerPctMap[ing.name] = bPct

            val param = paramMap[normalizeName(ing.name)] ?: continue
            totalLiquid += ing.weightGrams * (param.liquidPct / 100.0)
            totalSweet += ing.weightGrams * (param.sweetPct / 100.0)
            totalSalt += ing.weightGrams * (param.saltPct / 100.0)
            totalFat += ing.weightGrams * (param.fatPct / 100.0)
            if (param.isDry) {
                totalDryBase += ing.weightGrams
            }
        }

        val hydration = if (totalDryBase > 0.0) (totalLiquid / totalDryBase) * 100.0 else 0.0
        val sweetness = if (totalDough > 0.0) (totalSweet / totalDough) * 100.0 else 0.0
        val saltiness = if (totalDough > 0.0) (totalSalt / totalDough) * 100.0 else 0.0
        val fat = if (totalDough > 0.0) (totalFat / totalDough) * 100.0 else 0.0

        return FormulationMetrics(
            totalDoughWeightGrams = totalDough,
            totalFlourGrams = totalFlour,
            hydrationPct = hydration,
            sweetnessPct = sweetness,
            saltinessPct = saltiness,
            fatPct = fat,
            bakerPercentages = bakerPctMap
        )
    }

    fun scaleRecipe(
        ingredients: List<RecipeIngredientEntity>,
        parameters: List<IngredientParameterEntity>,
        targetTotalWeightGrams: Double
    ): List<ScaledIngredient> {
        val currentTotal = ingredients.sumOf { it.weightGrams }
        if (currentTotal <= 0.0 || targetTotalWeightGrams <= 0.0) return emptyList()

        val factor = targetTotalWeightGrams / currentTotal
        val totalFlour = ingredients.filter { it.isFlour }.sumOf { it.weightGrams }
        val paramMap = parameters.associateBy { it.normalizedName }

        return ingredients.map { ing ->
            val param = paramMap[normalizeName(ing.name)]
            val useDecimals = param?.useDecimals ?: false
            val rawScaled = ing.weightGrams * factor
            val rounded = if (useDecimals) round(rawScaled * 100.0) / 100.0 else round(rawScaled)
            val bPct = if (totalFlour > 0.0) (ing.weightGrams / totalFlour) * 100.0 else 0.0

            ScaledIngredient(
                name = ing.name,
                scaledWeightGrams = rounded,
                bakerPercent = bPct,
                useDecimals = useDecimals
            )
        }
    }
}