package com.app.farine.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DraftValidationTest {

    @Test
    fun parseFlexibleDouble_acceptsCommaDotAndTrimsWhitespace() {
        assertEquals(250.0, parseFlexibleDouble("250")!!, 0.0001)
        assertEquals(1.5, parseFlexibleDouble(" 1,5 ")!!, 0.0001)
        assertEquals(72.25, parseFlexibleDouble("72.25")!!, 0.0001)
    }

    @Test
    fun parseFlexibleDouble_rejectsBlanksTextAndNonFinite() {
        assertNull(parseFlexibleDouble(null))
        assertNull(parseFlexibleDouble(""))
        assertNull(parseFlexibleDouble("   "))
        assertNull(parseFlexibleDouble("abc"))
        assertNull(parseFlexibleDouble("NaN"))
        assertNull(parseFlexibleDouble("Infinity"))
        assertNull(parseFlexibleDouble("-Infinity"))
    }

    @Test
    fun validateDraftForPersistence_allowsHeaderOnlyRecipeWithoutItems() {
        val draft = NewRecipeDraftState(
            recipeName = "Masa base solo encabezado",
            ingredients = emptyList(),
            preparations = emptyList(),
            steps = emptyList()
        )
        assertEquals(DraftValidationResult.Valid, validateDraftForPersistence(draft))
    }

    @Test
    fun validateDraftForPersistence_rejectsBlankRecipeName() {
        val result = validateDraftForPersistence(sampleDraft(recipeName = "   "))
        assertTrue(result is DraftValidationResult.Invalid)
        assertEquals("recipeName", (result as DraftValidationResult.Invalid).field)
    }

    @Test
    fun validateDraftForPersistence_rejectsRecipeNameOver140Chars() {
        val result = validateDraftForPersistence(sampleDraft(recipeName = "A".repeat(141)))
        assertTrue(result is DraftValidationResult.Invalid)
        assertEquals("recipeName", (result as DraftValidationResult.Invalid).field)
    }

    @Test
    fun validateDraftForPersistence_requiresStepsWhenFlagIsTrue() {
        val result = validateDraftForPersistence(
            sampleDraft(steps = listOf(MethodStepDraft(description = "  "))),
            requireSteps = true
        )
        assertTrue(result is DraftValidationResult.Invalid)
        assertEquals("steps", (result as DraftValidationResult.Invalid).field)
    }

    @Test
    fun validateDraftForPersistence_acceptsCommaDecimalInIngredientAmount() {
        val result = validateDraftForPersistence(
            sampleDraft(
                ingredients = listOf(
                    IngredientItemDraft(name = "Harina", amount = "588,5", isFlour = true, isDry = true)
                )
            ),
            requireAtLeastOneIngredient = true
        )
        assertEquals(DraftValidationResult.Valid, result)
    }

    @Test
    fun validateDraftForPersistence_rejectsNegativeIngredientAmount() {
        val result = validateDraftForPersistence(
            sampleDraft(
                ingredients = listOf(
                    IngredientItemDraft(name = "Agua", amount = "-10", isFlour = false, isDry = false)
                )
            )
        )
        assertTrue(result is DraftValidationResult.Invalid)
        val invalid = result as DraftValidationResult.Invalid
        assertEquals("ingredients", invalid.field)
        assertNotNull(invalid.message)
    }

    @Test
    fun validateDraftForPersistence_requiresIngredientWithNameWhenFlagIsTrue() {
        val result = validateDraftForPersistence(
            sampleDraft(
                ingredients = listOf(
                    IngredientItemDraft(name = "   ", amount = "500", isFlour = true, isDry = true)
                )
            ),
            requireAtLeastOneIngredient = true
        )
        assertTrue(result is DraftValidationResult.Invalid)
        assertEquals("ingredients", (result as DraftValidationResult.Invalid).field)
    }

    private fun sampleDraft(
        recipeName: String = "Pan campesino",
        steps: List<MethodStepDraft> = listOf(MethodStepDraft(description = "Amasar y hornear.")),
        ingredients: List<IngredientItemDraft> = listOf(
            IngredientItemDraft(name = "Harina de trigo", amount = "588", isFlour = true, isDry = true)
        )
    ) = NewRecipeDraftState(
        recipeName = recipeName,
        steps = steps,
        ingredients = ingredients
    )
}
