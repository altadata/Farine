package com.app.farine.data.local
import com.app.farine.ui.RecipePersistenceBridge

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.app.farine.ui.IngredientItemDraft
import com.app.farine.ui.NewRecipeDraftState
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PanPitaPersistenceFlowTest {

    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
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
    fun panPita_createReloadAndAddWater_doesNotDuplicateRecipeOrHeader() = runBlocking {
        val initialDraft = NewRecipeDraftState(
            loadedRecipeId = null,
            recipeName = "Pan pita",
            status = "Borrador",
            notes = "Prueba de flujo inicial",
            ingredients = listOf(
                IngredientItemDraft(
                    name = "Harina Panadera",
                    amount = "280",
                    unit = "g",
                    isFlour = true,
                    isDry = true
                )
            ),
            steps = emptyList()
        )

        val createResult = RecipePersistenceBridge.persist(
            db = db,
            draft = initialDraft,
            existingSummaries = emptyList()
        )
        assertTrue("Debe guardar la receta inicial", createResult.isSuccess)

        val readableDb = db.openHelper.readableDatabase
        val savedId = readableDb
            .query(
                "SELECT id FROM recipes WHERE LOWER(TRIM(title)) = LOWER(TRIM(?))",
                arrayOf("Pan pita")
            )
            .use { c ->
                assertTrue("Debe existir la receta 'Pan pita'", c.moveToFirst())
                c.getLong(0)
            }

        val countAfterCreate = readableDb
            .query(
                "SELECT COUNT(*) FROM recipes WHERE LOWER(TRIM(title)) = LOWER(TRIM(?))",
                arrayOf("Pan pita")
            )
            .use { c -> assertTrue(c.moveToFirst()); c.getInt(0) }
        assertEquals("No debe existir encabezado/receta duplicada", 1, countAfterCreate)

        val updatedDraft = NewRecipeDraftState(
            loadedRecipeId = savedId,
            recipeName = "Pan pita",
            status = "Borrador",
            notes = "Prueba con agua agregada",
            ingredients = listOf(
                IngredientItemDraft(
                    name = "Harina Panadera",
                    amount = "280",
                    unit = "g",
                    isFlour = true,
                    isDry = true
                ),
                IngredientItemDraft(
                    name = "Agua",
                    amount = "140",
                    unit = "g",
                    isFlour = false,
                    isDry = false
                )
            ),
            steps = emptyList()
        )

        val updateResult = RecipePersistenceBridge.persist(
            db = db,
            draft = updatedDraft,
            existingSummaries = emptyList()
        )
        assertTrue("Debe actualizar la receta con Agua 140 g", updateResult.isSuccess)

        val countAfterUpdate = readableDb
            .query(
                "SELECT COUNT(*) FROM recipes WHERE LOWER(TRIM(title)) = LOWER(TRIM(?))",
                arrayOf("Pan pita")
            )
            .use { c -> assertTrue(c.moveToFirst()); c.getInt(0) }
        assertEquals("Encabezado/receta duplicado tras agregar Agua", 1, countAfterUpdate)

        val ingredientsCount = readableDb
            .query("SELECT COUNT(*) FROM recipe_ingredients WHERE recipeId = ?", arrayOf(savedId))
            .use { c -> assertTrue(c.moveToFirst()); c.getInt(0) }
        assertEquals(2, ingredientsCount)

        val orphanIngredients = readableDb
            .query(
                """
                SELECT COUNT(*) FROM recipe_ingredients ri
                WHERE NOT EXISTS (SELECT 1 FROM recipes r WHERE r.id = ri.recipeId)
                """.trimIndent()
            )
            .use { c -> assertTrue(c.moveToFirst()); c.getInt(0) }
        assertEquals(0, orphanIngredients)
        assertNotNull(savedId)
    }

    @Test
    fun panPita_whitespaceAndCaseVariant_doesNotDuplicateRecipeOrHeader() = runBlocking {
        val initialDraft = NewRecipeDraftState(
            loadedRecipeId = null,
            recipeName = "Pan pita",
            status = "Borrador",
            notes = "Base",
            ingredients = listOf(
                IngredientItemDraft(
                    name = "Harina Panadera",
                    amount = "280",
                    unit = "g",
                    isFlour = true,
                    isDry = true
                )
            ),
            steps = emptyList()
        )

        val firstResult = RecipePersistenceBridge.persist(
            db = db,
            draft = initialDraft,
            existingSummaries = emptyList()
        )
        assertTrue("Debe guardar la receta inicial", firstResult.isSuccess)

        val readableDb = db.openHelper.readableDatabase
        val savedId = readableDb
            .query(
                "SELECT id FROM recipes WHERE LOWER(TRIM(title)) = LOWER(TRIM(?))",
                arrayOf("Pan pita")
            )
            .use { c ->
                assertTrue("Debe existir 'Pan pita'", c.moveToFirst())
                c.getLong(0)
            }

        val variantDraft = initialDraft.copy(
            loadedRecipeId = savedId,
            recipeName = "  PAN PITA ",
            notes = "Variante con espacios y mayÃºsculas"
        )

        val secondResult = RecipePersistenceBridge.persist(
            db = db,
            draft = variantDraft,
            existingSummaries = emptyList()
        )
        assertTrue("Debe persistir la variante sin fallar", secondResult.isSuccess)

        val totalRecipes = readableDb
            .query("SELECT COUNT(*) FROM recipes")
            .use { c -> assertTrue(c.moveToFirst()); c.getInt(0) }
        assertEquals("No debe crearse una segunda receta para '  PAN PITA '", 1, totalRecipes)

        val distinctNormalizedHeaders = readableDb
            .query("SELECT COUNT(DISTINCT LOWER(TRIM(title))) FROM recipes")
            .use { c -> assertTrue(c.moveToFirst()); c.getInt(0) }
        assertEquals("No debe duplicarse el encabezado normalizado", 1, distinctNormalizedHeaders)

        val orphanIngredients = readableDb
            .query(
                """
                SELECT COUNT(*) FROM recipe_ingredients ri
                WHERE NOT EXISTS (SELECT 1 FROM recipes r WHERE r.id = ri.recipeId)
                """.trimIndent()
            )
            .use { c -> assertTrue(c.moveToFirst()); c.getInt(0) }
        assertEquals(0, orphanIngredients)
    }

    @Test
    fun panPita_nullLoadedIdWithWhitespaceVariant_blocksOrUpdatesWithoutDuplicate() = runBlocking {
        val initialDraft = NewRecipeDraftState(
            loadedRecipeId = null,
            recipeName = "Pan pita",
            status = "Borrador",
            notes = "Original",
            ingredients = listOf(
                IngredientItemDraft(
                    name = "Harina Panadera",
                    amount = "280",
                    unit = "g",
                    isFlour = true,
                    isDry = true
                )
            ),
            steps = emptyList()
        )

        val firstResult = RecipePersistenceBridge.persist(
            db = db,
            draft = initialDraft,
            existingSummaries = emptyList()
        )
        assertTrue("Debe guardar la receta inicial", firstResult.isSuccess)

        val readableDb = db.openHelper.readableDatabase
        val (originalId, originalNotes) = readableDb
            .query(
                "SELECT id, notes FROM recipes WHERE LOWER(TRIM(title)) = LOWER(TRIM(?))",
                arrayOf("Pan pita")
            )
            .use { c ->
                assertTrue("Debe existir 'Pan pita'", c.moveToFirst())
                c.getLong(0) to (c.getString(1) ?: "")
            }

        val duplicateAttemptDraft = initialDraft.copy(
            loadedRecipeId = null,
            recipeName = "  PAN PITA ",
            notes = "Intento con loadedRecipeId null"
        )

        val secondResult = RecipePersistenceBridge.persist(
            db = db,
            draft = duplicateAttemptDraft,
            existingSummaries = emptyList()
        )

        val totalRecipes = readableDb
            .query("SELECT COUNT(*) FROM recipes")
            .use { c -> assertTrue(c.moveToFirst()); c.getInt(0) }
        assertEquals(
            "No debe existir más de una receta para 'Pan pita' / '  PAN PITA '",
            1,
            totalRecipes
        )

        val (afterId, afterNotes) = readableDb
            .query("SELECT id, notes FROM recipes LIMIT 1")
            .use { c -> assertTrue(c.moveToFirst()); c.getLong(0) to (c.getString(1) ?: "") }
        assertEquals("Debe conservar el mismo id de receta", originalId, afterId)

        if (secondResult.isFailure) {
            assertEquals(
                "Si persist bloquea el duplicado, no debe mutar las notas originales",
                originalNotes,
                afterNotes
            )
        } else {
            assertEquals(
                "Si persist actualiza en lugar de bloquear, debe reflejar el nuevo borrador",
                "Intento con loadedRecipeId null",
                afterNotes
            )
        }

        val orphanIngredients = readableDb
            .query(
                """
                SELECT COUNT(*) FROM recipe_ingredients ri
                WHERE NOT EXISTS (SELECT 1 FROM recipes r WHERE r.id = ri.recipeId)
                """.trimIndent()
            )
            .use { c -> assertTrue(c.moveToFirst()); c.getInt(0) }
        assertEquals(0, orphanIngredients)
    }
}