package com.app.farine.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.app.farine.data.local.entity.AdditiveEntity
import com.app.farine.data.local.entity.CategoryEntity
import com.app.farine.data.local.entity.IngredientParameterEntity
import com.app.farine.data.local.entity.ProductionBatchEntity
import com.app.farine.data.local.entity.ProductionIngredientEntity
import com.app.farine.data.local.entity.RecipeEntity
import com.app.farine.data.local.entity.RecipeIngredientEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IngredientParameterDao {
    @Query("SELECT * FROM ingredient_parameters ORDER BY name ASC")
    fun observeAll(): Flow<List<IngredientParameterEntity>>

    @Query("SELECT * FROM ingredient_parameters")
    suspend fun getAllOnce(): List<IngredientParameterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: IngredientParameterEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<IngredientParameterEntity>)

    @Delete
    suspend fun delete(item: IngredientParameterEntity)

    @Query("DELETE FROM ingredient_parameters")
    suspend fun clearAll()
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories")
    suspend fun getAllOnce(): List<CategoryEntity>

    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<CategoryEntity>)

    @Delete
    suspend fun delete(item: CategoryEntity)

    @Query("DELETE FROM categories")
    suspend fun clearAll()
}

@Dao
interface AdditiveDao {
    @Query("SELECT * FROM additives")
    suspend fun getAllOnce(): List<AdditiveEntity>

    @Query("SELECT * FROM additives ORDER BY name ASC")
    fun observeAll(): Flow<List<AdditiveEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AdditiveEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<AdditiveEntity>)

    @Delete
    suspend fun delete(item: AdditiveEntity)

    @Query("DELETE FROM additives")
    suspend fun clearAll()
}

@Dao
interface RecipeDao {
    @Query("SELECT * FROM recipes ORDER BY id ASC")
    suspend fun getAllRecipesOrdered(): List<RecipeEntity>

    @Query("SELECT * FROM recipe_ingredients WHERE recipeId = :recipeId ORDER BY sortOrder ASC, id ASC")
    suspend fun getIngredientsForRecipe(recipeId: Long): List<RecipeIngredientEntity>
    @Query("SELECT * FROM recipes ORDER BY id DESC LIMIT 10")
    fun observeRecentRecipes(): kotlinx.coroutines.flow.Flow<List<RecipeEntity>>

    @Query("DELETE FROM recipes WHERE id = :recipeId")
    suspend fun deleteRecipeById(recipeId: Long): Int

    @Query("SELECT * FROM recipes WHERE LOWER(TRIM(title)) = LOWER(TRIM(:title)) LIMIT 1")
    suspend fun findRecipeByNormalizedTitle(title: String): RecipeEntity?

    @Query("DELETE FROM recipes WHERE title = :title")
    suspend fun deleteRecipesByTitle(title: String): Int

    @Query("UPDATE recipes SET sourceType = :sourceType WHERE id = :recipeId")
    suspend fun updateRecipeSourceType(recipeId: Long, sourceType: String): Int
    @Query("SELECT * FROM recipes ORDER BY id DESC")
    fun observeAllRecipes(): kotlinx.coroutines.flow.Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes ORDER BY lastViewedAt DESC")
    fun observeRecent(): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes WHERE title LIKE '%' || :query || '%' ORDER BY lastViewedAt DESC")
    fun search(query: String): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipe_ingredients WHERE recipeId = :recipeId ORDER BY sortOrder ASC")
    suspend fun getIngredients(recipeId: Long): List<RecipeIngredientEntity>

    @Insert
    suspend fun insertRecipe(recipe: RecipeEntity): Long

    @Update
    suspend fun updateRecipe(recipe: RecipeEntity)

    @Delete
    suspend fun deleteRecipe(recipe: RecipeEntity)

    @Insert
    suspend fun insertIngredients(items: List<RecipeIngredientEntity>)

    @Query("SELECT * FROM recipe_ingredients ORDER BY recipeId ASC, sortOrder ASC, id ASC")
    suspend fun getAllRecipeIngredients(): List<RecipeIngredientEntity>
    @Query("DELETE FROM recipe_ingredients WHERE recipeId = :recipeId")
    suspend fun deleteIngredientsForRecipe(recipeId: Long): Int
    @Query("DELETE FROM recipes")
    suspend fun clearAll()
}

@Dao
interface ProductionDao {
    @Query("SELECT * FROM production_batches ORDER BY startDateMillis DESC")
    fun observeBatches(): Flow<List<ProductionBatchEntity>>

    @Insert
    suspend fun insertBatch(batch: ProductionBatchEntity): Long

    @Insert
    suspend fun insertBatchIngredients(items: List<ProductionIngredientEntity>)

    @Query("DELETE FROM production_batches")
    suspend fun clearAll()
}