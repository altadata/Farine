package com.app.farine.integration

import com.app.farine.data.local.RecipeMergeHelper

import com.app.farine.data.local.AppDatabase

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.app.farine.data.local.entity.RecipeEntity
import com.app.farine.data.local.entity.RecipeIngredientEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecipeMergeHelperTest {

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
    fun mergeDuplicates_preservesAllIngredients_whenCanonicalIsHeaderOnly() = runBlocking {
        val dao = db.recipeDao()

        dao.insertRecipe(
            RecipeEntity(0L, "Pan pita", "", "", "NEW_RECIPE")
        )

        val duplicateId = dao.insertRecipe(
            RecipeEntity(0L, "  PAN   pita ", "Amasar y hornear", "Guardada", "PROCESSED_RECIPE")
        )

        dao.insertIngredients(
            listOf(
                RecipeIngredientEntity(recipeId = duplicateId, name = "Harina de trigo", weightGrams = 500.0, isFlour = true, sortOrder = 0),
                RecipeIngredientEntity(recipeId = duplicateId, name = "Agua", weightGrams = 310.0, isFlour = false, sortOrder = 1),
                RecipeIngredientEntity(recipeId = duplicateId, name = "Sal", weightGrams = 10.0, isFlour = false, sortOrder = 2)
            )
        )

        val report = RecipeMergeHelper.mergeDuplicatesByNormalizedTitle(db)

        assertEquals(1, report.groupsMerged)
        assertEquals(1, report.recipesRemoved)
        assertEquals(3, report.ingredientsReassigned)

        val remainingRecipes = dao.getAllRecipesOrdered()
        assertEquals(1, remainingRecipes.size)

        val winner = remainingRecipes.first()
        val ingredients = dao.getIngredientsForRecipe(winner.id)

        assertEquals(3, ingredients.size)
        assertEquals(listOf("Harina de trigo", "Agua", "Sal"), ingredients.map { it.name })
        assertNotNull(dao.findRecipeByNormalizedTitle("pan pita"))
        assertEquals("MANUAL", winner.sourceType)
    }
}