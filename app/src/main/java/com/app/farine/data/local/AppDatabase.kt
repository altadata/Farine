package com.app.farine.data.local
import com.app.farine.data.local.entity.EquivalenciasSeed
import com.app.farine.data.local.entity.EquivalenciaEntity
import com.app.farine.data.local.dao.EquivalenciaDao

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.app.farine.data.local.dao.AdditiveDao
import com.app.farine.data.local.dao.CategoryDao
import com.app.farine.data.local.dao.IngredientParameterDao
import com.app.farine.data.local.dao.ProductionDao
import com.app.farine.data.local.dao.RecipeDao
import com.app.farine.data.local.entity.AdditiveEntity
import com.app.farine.data.local.entity.CategoryEntity
import com.app.farine.data.local.entity.IngredientParameterEntity
import com.app.farine.data.local.entity.ProductionBatchEntity
import com.app.farine.data.local.entity.ProductionIngredientEntity
import com.app.farine.data.local.entity.RecipeEntity
import com.app.farine.data.local.entity.RecipeIngredientEntity

@Database(
    entities = [
        IngredientParameterEntity::class,
        CategoryEntity::class,
        AdditiveEntity::class,
        RecipeEntity::class,
        RecipeIngredientEntity::class,
        ProductionBatchEntity::class,
        ProductionIngredientEntity::class,
        EquivalenciaEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ingredientParameterDao(): IngredientParameterDao
    abstract fun categoryDao(): CategoryDao
    abstract fun additiveDao(): AdditiveDao
    abstract fun recipeDao(): RecipeDao
    abstract fun productionDao(): ProductionDao
    abstract fun equivalenciaDao(): EquivalenciaDao

    companion object {
            val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE recipes ADD COLUMN pieceCount INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE recipes ADD COLUMN unitWeightGrams REAL NOT NULL DEFAULT 0.0")
        }
    }

    @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "recetario_ia.db"
                )
                    .addMigrations(MIGRATION_2_3)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
                INSTANCE = instance
                instance
            }
        }

        suspend fun seedIfEmpty(db: AppDatabase) {
            if (db.ingredientParameterDao().getAllOnce().isEmpty()) {
                db.ingredientParameterDao().insertAll(defaultParameters())
            }
            if (db.categoryDao().getAllOnce().isEmpty()) {
                db.categoryDao().insertAll(defaultCategories())
            }
            if (db.additiveDao().getAllOnce().isEmpty()) {
                db.additiveDao().insertAll(defaultAdditives())
            }
        }

        fun defaultParameters(): List<IngredientParameterEntity> = listOf(
            IngredientParameterEntity(name = "Harina de trigo", normalizedName = "harina de trigo", isDry = true, useDecimals = false),
            IngredientParameterEntity(name = "Harina de semola", normalizedName = "harina de semola", isDry = true, useDecimals = false),
            IngredientParameterEntity(name = "Agua", normalizedName = "agua", liquidPct = 100.0, isDry = false, useDecimals = false),
            IngredientParameterEntity(name = "Leche entera", normalizedName = "leche entera", liquidPct = 87.0, sweetPct = 5.0, fatPct = 3.5, isDry = false, useDecimals = false),
            IngredientParameterEntity(name = "Azucar", normalizedName = "azucar", sweetPct = 100.0, isDry = true, useDecimals = false),
            IngredientParameterEntity(name = "Sal", normalizedName = "sal", saltPct = 100.0, isDry = false, useDecimals = true),
            IngredientParameterEntity(name = "Mantequilla", normalizedName = "mantequilla", liquidPct = 16.0, fatPct = 82.0, isDry = false, useDecimals = false),
            IngredientParameterEntity(name = "Aceite de oliva", normalizedName = "aceite de oliva", fatPct = 100.0, isDry = false, useDecimals = false),
            IngredientParameterEntity(name = "Levadura seca", normalizedName = "levadura seca", isDry = false, useDecimals = true),
            IngredientParameterEntity(name = "Huevo", normalizedName = "huevo", liquidPct = 75.0, fatPct = 10.0, isDry = false, useDecimals = false)
        )

        fun defaultCategories(): List<CategoryEntity> = listOf(
            CategoryEntity(name = "Galletas", minFatPct = 15.0, maxFatPct = 35.0, minSweetPct = 15.0, maxSweetPct = 35.0, minSaltPct = 0.2, maxSaltPct = 1.0, minHydrationPct = 10.0, maxHydrationPct = 25.0),
            CategoryEntity(name = "Bizcochos", minFatPct = 2.0, maxFatPct = 20.0, minSweetPct = 20.0, maxSweetPct = 35.0, minSaltPct = 0.1, maxSaltPct = 0.6, minHydrationPct = 45.0, maxHydrationPct = 75.0),
            CategoryEntity(name = "Ponques", minFatPct = 18.0, maxFatPct = 30.0, minSweetPct = 20.0, maxSweetPct = 32.0, minSaltPct = 0.2, maxSaltPct = 0.8, minHydrationPct = 35.0, maxHydrationPct = 55.0),
            CategoryEntity(name = "Pudines", minFatPct = 5.0, maxFatPct = 18.0, minSweetPct = 18.0, maxSweetPct = 30.0, minSaltPct = 0.1, maxSaltPct = 0.5, minHydrationPct = 55.0, maxHydrationPct = 85.0),
            CategoryEntity(name = "Panes de campo", minFatPct = 0.0, maxFatPct = 4.0, minSweetPct = 0.0, maxSweetPct = 2.0, minSaltPct = 1.0, maxSaltPct = 2.2, minHydrationPct = 62.0, maxHydrationPct = 80.0),
            CategoryEntity(name = "Masa brioche", minFatPct = 18.0, maxFatPct = 38.0, minSweetPct = 6.0, maxSweetPct = 16.0, minSaltPct = 0.8, maxSaltPct = 1.5, minHydrationPct = 48.0, maxHydrationPct = 62.0),
            CategoryEntity(name = "Masa de hojaldre", minFatPct = 25.0, maxFatPct = 45.0, minSweetPct = 0.0, maxSweetPct = 5.0, minSaltPct = 0.8, maxSaltPct = 1.5, minHydrationPct = 45.0, maxHydrationPct = 58.0)
        )

        fun defaultAdditives(): List<AdditiveEntity> = listOf(
            AdditiveEntity(whoCode = "E300", name = "Acido ascorbico (Vitamina C)", function = "Mejorante de harina / oxidante", recommendations = "Refuerza la red de gluten y mejora el volumen. Dosificar con precision.", minPctPerKg = 0.002, maxPctPerKg = 0.02),
            AdditiveEntity(whoCode = "E500(ii)", name = "Bicarbonato de sodio", function = "Leudante quimico", recommendations = "Combinar con un medio acido para evitar sabor residual alcalino.", minPctPerKg = 0.2, maxPctPerKg = 2.0),
            AdditiveEntity(whoCode = "E282", name = "Propionato de calcio", function = "Conservante antimoho", recommendations = "Ideal en pan de molde. No exceder para evitar interferir con la levadura.", minPctPerKg = 0.1, maxPctPerKg = 0.3),
            AdditiveEntity(whoCode = "E202", name = "Sorbato de potasio", function = "Conservante antifungico", recommendations = "Adecuado en pasteleria y rellenos; menos efectivo a pH alto.", minPctPerKg = 0.05, maxPctPerKg = 0.2),
            AdditiveEntity(whoCode = "E322", name = "Lecitina de soya", function = "Emulsionante", recommendations = "Mejora la suavidad de la miga y la retencion de humedad.", minPctPerKg = 0.1, maxPctPerKg = 0.5),
            AdditiveEntity(whoCode = "E415", name = "Goma xantana", function = "Espesante / estabilizante", recommendations = "Esencial en masas sin gluten para aportar elasticidad y estructura.", minPctPerKg = 0.1, maxPctPerKg = 1.0),
            AdditiveEntity(whoCode = "E336", name = "Cremor tartaro", function = "Estabilizante / acidificante", recommendations = "Estabiliza claras batidas y activa el bicarbonato en polvo para hornear.", minPctPerKg = 0.1, maxPctPerKg = 0.8),
            AdditiveEntity(whoCode = "E471", name = "Mono y digliceridos de acidos grasos", function = "Emulsionante / antienvejecimiento", recommendations = "Retarda el endurecimiento de la miga en panaderia blanda.", minPctPerKg = 0.2, maxPctPerKg = 0.6)
        )
    }
}