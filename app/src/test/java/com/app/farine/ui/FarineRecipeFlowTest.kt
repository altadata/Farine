package com.app.farine.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FarineRecipeFlowTest {

    @Test
    fun parsePieceCount_validPositiveInteger_returnsValue() {
        assertEquals(24, parsePieceCount("24"))
        assertEquals(1, parsePieceCount(" 1 "))
    }

    @Test
    fun parsePieceCount_zeroNegativeOrInvalid_returnsNull() {
        assertNull(parsePieceCount(""))
        assertNull(parsePieceCount("0"))
        assertNull(parsePieceCount("-5"))
        assertNull(parsePieceCount("12a"))
    }

    @Test
    fun parseUnitWeightGrams_validDecimalAndComma_returnsValue() {
        val gramsDot = parseUnitWeightGrams("85.5")
        val gramsComma = parseUnitWeightGrams("85,5")
        assertTrue(gramsDot != null && kotlin.math.abs(gramsDot - 85.5) < 0.0001)
        assertTrue(gramsComma != null && kotlin.math.abs(gramsComma - 85.5) < 0.0001)
    }

    @Test
    fun parseUnitWeightGrams_zeroNegativeOrBlank_returnsNull() {
        assertNull(parseUnitWeightGrams(""))
        assertNull(parseUnitWeightGrams("0"))
        assertNull(parseUnitWeightGrams("-10"))
        assertNull(parseUnitWeightGrams("abc"))
    }

    @Test
    fun prepareNewRecipeFromDashboard_savesActiveDraftAndResetsHeaderFields() {
        var savedDraft: NewRecipeDraftState? = null
        var appliedDraft: NewRecipeDraftState? = null

        val currentDraft = NewRecipeDraftState(
            source = "Receta",
            status = "Borrador",
            recipeName = "pan campesino",
            category = "panes",
            notes = "fermentacion larga",
            loadedRecipeId = 42L,
            pieceCount = "12",
            unitWeightGrams = "500"
        )

        prepareNewRecipeFromDashboard(
            currentDraft = currentDraft,
            source = "Dashboard",
            saveCurrent = { savedDraft = it },
            applyDraft = { appliedDraft = it }
        )

        assertTrue("Debio guardar la receta activa", savedDraft != null)
        assertEquals("Pan campesino", savedDraft?.recipeName)
        assertEquals("Panes", savedDraft?.category)
        assertEquals("Fermentacion larga", savedDraft?.notes)

        assertTrue("Debio aplicar un borrador limpio", appliedDraft != null)
        assertEquals("Dashboard", appliedDraft?.source)
        assertEquals("Borrador", appliedDraft?.status)
        assertEquals("", appliedDraft?.recipeName)
        assertEquals("", appliedDraft?.pieceCount)
        assertEquals("", appliedDraft?.unitWeightGrams)
        assertNull(appliedDraft?.loadedRecipeId)
    }

    @Test
    fun prepareNewRecipeFromDashboard_withoutLoadedHeader_doesNotSaveBeforeReset() {
        var saveCalled = false
        var appliedDraft: NewRecipeDraftState? = null

        val currentDraft = NewRecipeDraftState(
            source = "Receta",
            status = "Borrador",
            recipeName = "",
            loadedRecipeId = null,
            pieceCount = "6",
            unitWeightGrams = "100"
        )

        prepareNewRecipeFromDashboard(
            currentDraft = currentDraft,
            source = "Recetas",
            saveCurrent = { saveCalled = true },
            applyDraft = { appliedDraft = it }
        )

        assertFalse("No debe guardar si no hay encabezado registrado", saveCalled)
        assertEquals("Recetas", appliedDraft?.source)
        assertEquals("", appliedDraft?.pieceCount)
        assertEquals("", appliedDraft?.unitWeightGrams)
    }

    @Test
    fun prepareNewRecipeFromDashboard_blankDraftWithId_doesNotSaveBeforeReset() {
        var saveCalled = false
        var appliedDraft: NewRecipeDraftState? = null

        val currentDraft = NewRecipeDraftState(
            source = "Receta",
            status = "Borrador",
            recipeName = "   ",
            category = "",
            notes = "",
            loadedRecipeId = 99L,
            pieceCount = "12",
            unitWeightGrams = "250"
        )

        prepareNewRecipeFromDashboard(
            currentDraft = currentDraft,
            source = "Dashboard",
            saveCurrent = { saveCalled = true },
            applyDraft = { appliedDraft = it }
        )

        assertFalse("No debe guardar si el borrador esta en blanco aunque tenga ID", saveCalled)
        assertTrue("Debio aplicar un borrador limpio", appliedDraft != null)
        assertEquals("Dashboard", appliedDraft?.source)
        assertEquals("Borrador", appliedDraft?.status)
        assertEquals("", appliedDraft?.recipeName)
        assertEquals("", appliedDraft?.pieceCount)
        assertEquals("", appliedDraft?.unitWeightGrams)
        assertNull(appliedDraft?.loadedRecipeId)
    }
}
