package com.app.farine.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.app.farine.ui.IngredientItemDraft
import com.app.farine.ui.NewRecipeDraftState
import com.app.farine.ui.RecipePersistenceBridge
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecipeSaveValidationTest {
    private lateinit var db: AppDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun saveRecipe_withoutIngredients_failsAndDoesNotInsertHeader() = runBlocking {
        val draft = NewRecipeDraftState(
            loadedRecipeId = null,
            recipeName = "Pan sin ingredientes",
            status = "Borrador",
            notes = "Invalida",
            ingredients = emptyList(),
            steps = emptyList()
        )
        val result = RecipePersistenceBridge.persist(db, draft, emptyList())
        assertTrue(result.isFailure)
        val count = db.openHelper.readableDatabase
            .query("SELECT COUNT(*) FROM recipes")
            .use { c -> c.moveToFirst(); c.getInt(0) }
        assertEquals(0, count)
    }

    @Test
    fun saveRecipe_firstTimeWithValidIngredient_succeeds() = runBlocking {
        val draft = NewRecipeDraftState(
            loadedRecipeId = null,
            recipeName = "Masa madre base",
            status = "Borrador",
            notes = "Primera vez",
            ingredients = listOf(
                IngredientItemDraft(name = "Harina de fuerza", amount = "500", unit = "g", isFlour = true, isDry = true)
            ),
            steps = emptyList()
        )
        val result = RecipePersistenceBridge.persist(db, draft, emptyList())
        assertTrue(result.isSuccess)
    }

    @Test
    fun saveRecipe_duplicateNameCaseAndWhitespace_failsEvenWithEmptySummaries() = runBlocking {
        val base = NewRecipeDraftState(
            loadedRecipeId = null,
            recipeName = "Pan pita",
            status = "Borrador",
            notes = "Original",
            ingredients = listOf(
                IngredientItemDraft(name = "Harina Panadera", amount = "280", unit = "g", isFlour = true, isDry = true)
            ),
            steps = emptyList()
        )
        assertTrue(RecipePersistenceBridge.persist(db, base, emptyList()).isSuccess)

        val dup = base.copy(loadedRecipeId = null, recipeName = "  PAN PITA ")
        val second = RecipePersistenceBridge.persist(db, dup, emptyList())
        assertTrue(second.isFailure)

        val count = db.openHelper.readableDatabase
            .query("SELECT COUNT(*) FROM recipes")
            .use { c -> c.moveToFirst(); c.getInt(0) }
        assertEquals(1, count)
    }
}
