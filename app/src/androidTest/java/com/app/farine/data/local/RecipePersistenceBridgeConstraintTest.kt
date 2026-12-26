package com.app.farine.data.local
import com.app.farine.ui.IngredientItemDraft

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.app.farine.data.local.entity.RecipeEntity
import com.app.farine.data.local.entity.RecipeIngredientEntity
import com.app.farine.ui.NewRecipeDraftState
import com.app.farine.ui.RecipePersistenceBridge
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecipePersistenceBridgeConstraintTest {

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
    fun persist_returnsFailure_whenSqliteConstraintExceptionIsTriggeredOnInsert() = runBlocking {
        val existingId = db.recipeDao().insertRecipe(
            RecipeEntity(
                title = "Pan Campesino",
                procedureSteps = "Amasar y hornear",
                aiNotes = "Base",
                sourceType = "NEW_RECIPE"
            )
        )
        db.recipeDao().insertIngredients(
            listOf(
                RecipeIngredientEntity(
                    recipeId = existingId,
                    name = "Harina de trigo",
                    weightGrams = 500.0,
                    isFlour = true,
                    sortOrder = 0
                )
            )
        )

        // Trigger ABORT en INSERT para forzar SQLiteConstraintException real en SQLite
        db.openHelper.writableDatabase.execSQL(
            """
            CREATE TRIGGER IF NOT EXISTS trg_recipes_abort_insert_test
            BEFORE INSERT ON recipes
            BEGIN
                SELECT RAISE(ABORT, 'UNIQUE constraint failed: recipes.title');
            END;
            """.trimIndent()
        )

        // Usamos un titulo distinto para evitar que findRecipeByNormalizedTitle entre por updateRecipe
        val draftForInsert = NewRecipeDraftState(
            loadedRecipeId = null,
            recipeName = "Pan Campesino Especial",
            status = "Borrador",
            notes = "Intento de insercion bloqueado por restriccion",
            ingredients = emptyList(),
            steps = emptyList()
        )

        val result = RecipePersistenceBridge.persist(
            db = db,
            draft = draftForInsert,
            existingSummaries = emptyList()
        )

        assertTrue("Se esperaba Result.failure ante SQLiteConstraintException", result.isFailure)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertTrue(exception is IllegalStateException)

        val countAfter = db.openHelper.readableDatabase
            .query("SELECT COUNT(*) FROM recipes")
            .use { cursor ->
                cursor.moveToFirst()
                cursor.getInt(0)
            }
        assertEquals(1, countAfter)
    }

    @Test
    fun persist_returnsFailure_whenSqliteConstraintExceptionIsTriggeredOnUpdate() = runBlocking {
        val existingId = db.recipeDao().insertRecipe(
            RecipeEntity(
                title = "Pan Campesino",
                procedureSteps = "Amasar y hornear",
                aiNotes = "Base",
                sourceType = "NEW_RECIPE"
            )
        )
        db.openHelper.writableDatabase.execSQL(
            """
            CREATE TRIGGER IF NOT EXISTS trg_recipes_abort_update_test
            BEFORE UPDATE ON recipes
            BEGIN
                SELECT RAISE(ABORT, 'UNIQUE constraint failed: recipes.title');
            END;
            """.trimIndent()
        )
        try {
            val result = RecipePersistenceBridge.persist(
                db = db,
                draft = NewRecipeDraftState(
                    loadedRecipeId = existingId,
                    recipeName = "Pan Campesino Editado",
                    status = "Borrador",
                    notes = "Bloqueado por restriccion",
                    ingredients = emptyList(),
                    steps = emptyList()
                ),
                existingSummaries = emptyList()
            )
            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is IllegalStateException)
        } finally {
            db.openHelper.writableDatabase.execSQL("DROP TRIGGER IF EXISTS trg_recipes_abort_update_test")
        }
    }

    @Test
    fun persist_returnsFailure_whenSqliteConstraintExceptionIsTriggeredOnInsertIngredients() = runBlocking {
        val existingId = db.recipeDao().insertRecipe(
            RecipeEntity(
                title = "Pan Campesino",
                procedureSteps = "Amasar y hornear",
                aiNotes = "Base",
                sourceType = "NEW_RECIPE"
            )
        )
        db.openHelper.writableDatabase.execSQL(
            """
            CREATE TRIGGER IF NOT EXISTS trg_recipe_ingredients_abort_insert_test
            BEFORE INSERT ON recipe_ingredients
            BEGIN
                SELECT RAISE(ABORT, 'FOREIGN KEY constraint failed');
            END;
            """.trimIndent()
        )
        try {
            val result = RecipePersistenceBridge.persist(
                db = db,
                draft = NewRecipeDraftState(
                    loadedRecipeId = existingId,
                    recipeName = "Pan Campesino",
                    status = "Borrador",
                    notes = "Base",
                    ingredients = listOf(IngredientItemDraft(name = "Harina de fuerza", amount = "500", unit = "g", isFlour = true, isDry = true)),
                    steps = emptyList()
                ),
                existingSummaries = emptyList()
            )
            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is IllegalStateException)
        } finally {
            db.openHelper.writableDatabase.execSQL("DROP TRIGGER IF EXISTS trg_recipe_ingredients_abort_insert_test")
        }
    }
}
