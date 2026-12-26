package com.app.farine.data.local

import android.database.sqlite.SQLiteConstraintException
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppDatabaseMigrationTest {

    private val dbName = "migration-test.db"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Before
    fun cleanDb() {
        InstrumentationRegistry.getInstrumentation().targetContext.deleteDatabase(dbName)
    }

    @Test
    fun insertOrphanRecipeIngredientFailsForeignKey() {
        helper.createDatabase(dbName, 2).apply {
            execSQL("PRAGMA foreign_keys = ON")

            var failedWithConstraint = false
            try {
                execSQL(
                    """
                    INSERT INTO recipe_ingredients (recipeId, name, weightGrams, isFlour, sortOrder)
                    VALUES (9999, 'Harina huérfana', 500.0, 1, 0)
                    """.trimIndent()
                )
            } catch (_: SQLiteConstraintException) {
                failedWithConstraint = true
            }

            assertTrue(
                "Se esperaba SQLiteConstraintException al insertar recipeId=9999 sin receta padre",
                failedWithConstraint
            )

            query("SELECT COUNT(*) FROM recipe_ingredients WHERE recipeId = 9999").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(0, c.getInt(0))
            }
            close()
        }
    }

    @Test
    fun recipeDeleteCascadesToRecipeIngredients() {
        val now = 1735160000000L
        helper.createDatabase(dbName, 2).apply {
            execSQL("PRAGMA foreign_keys = ON")

            execSQL(
                """
                INSERT INTO recipes (
                    id, title, category, procedureSteps, aiNotes, sourceType, lastViewedAt, createdAt, updatedAt
                ) VALUES (
                    1, 'Pan de campo prueba', 'Panes de campo', '[]', '', 'manual', $now, $now, $now
                )
                """.trimIndent()
            )

            execSQL(
                """
                INSERT INTO recipe_ingredients (recipeId, name, weightGrams, isFlour, sortOrder)
                VALUES (1, 'Harina de trigo', 1000.0, 1, 0)
                """.trimIndent()
            )

            execSQL("DELETE FROM recipes WHERE id = 1")

            query("SELECT COUNT(*) FROM recipe_ingredients WHERE recipeId = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(0, c.getInt(0))
            }
            close()
        }
    }
}
