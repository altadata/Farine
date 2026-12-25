param([string]$ProjectRoot = "C:\DESARROLLOS\ANDROID\Recetario")
$ErrorActionPreference = "Stop"
Write-Host "=== Desplegando Recetario IA (v1.1) en $ProjectRoot ===" -ForegroundColor Cyan

$dirs = @(
    "docs",
    "scripts",
    "app\src\main\java\com\app\recetario\data\local\entity",
    "app\src\main\java\com\app\recetario\data\local\dao",
    "app\src\main\java\com\app\recetario\data\local",
    "app\src\main\java\com\app\recetario\data\security",
    "app\src\main\java\com\app\recetario\domain\model",
    "app\src\main\java\com\app\recetario\domain\calculator",
    "app\src\main\java\com\app\recetario\ui"
)
foreach ($d in $dirs) {
    New-Item -ItemType Directory -Path (Join-Path $ProjectRoot $d) -Force | Out-Null
}

function Save-Doc([string]$rel, [string]$text) {
    $p = Join-Path $ProjectRoot $rel
    [System.IO.File]::WriteAllText($p, $text, [System.Text.UTF8Encoding]::new($false))
    Write-Host "  [OK] $rel" -ForegroundColor DarkGray
}

Save-Doc "docs\prompt-maestro-recetario-ia.md" "# Prompt Maestro - Recetario IA (v1.1)`n`n- UI: Jetpack Compose + Material 3`n- BD: Room + KSP (pesos en gramos)`n- Parametros: liquidPct, sweetPct, saltPct, fatPct (0-100), isDry, useDecimals`n- IA: gemini-2.5-flash (API key cifrada con Android Keystore + AES-256 GCM)`n- QA: 3 toques en Configuracion para confirmar borrado de BD`n"
Save-Doc "docs\guia-instalacion.md" "# Guia de Instalacion`n`n1. Verificar JAVA_HOME y adb.`n2. Ejecutar: .\gradlew.bat assembleDebug --no-configuration-cache`n3. Instalar: adb install -r .\app\build\outputs\apk\debug\app-debug.apk`n"
Save-Doc "docs\guia-usuario.md" "# Guia de Usuario`n`n- Dashboard: Escanear, Nueva, Agregar, Buscar.`n- Cajon: Home, Configuracion, Parametros, Salir.`n- QA: 3 toques en Configuracion abre dialogo de borrado de BD.`n"
Save-Doc "docs\especificaciones-funcionales.md" "# Especificaciones Funcionales (v1.1)`n`n- Formula panadera sobre total de harina.`n- Hidratacion sobre ingredientes con parametros e isDry=true.`n- Escalado inmutable en production_batches.`n"
Save-Doc "docs\documentacion-tecnica.md" "# Documentacion Tecnica (v1.1)`n`n- Entidades Room: IngredientParameterEntity, RecipeEntity, RecipeIngredientEntity, ProductionBatchEntity, ProductionIngredientEntity.`n- Seguridad: ApiKeyStore (AES-256 GCM).`n"

Save-Doc "app\src\main\java\com\app\recetario\data\local\entity\IngredientParameterEntity.kt" @"
package com.app.recetario.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "ingredient_parameters",
    indices = [Index(value = ["normalizedName"], unique = true)]
)
data class IngredientParameterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val normalizedName: String,
    val liquidPct: Double = 0.0,
    val sweetPct: Double = 0.0,
    val saltPct: Double = 0.0,
    val fatPct: Double = 0.0,
    val isDry: Boolean = false,
    val useDecimals: Boolean = false
)
"@

Save-Doc "app\src\main\java\com\app\recetario\data\local\entity\RecipeEntity.kt" @"
package com.app.recetario.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String = "Panaderia",
    val procedureSteps: String = "",
    val aiNotes: String = "",
    val sourceType: String = "MANUAL",
    val lastViewedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
"@

Save-Doc "app\src\main\java\com\app\recetario\data\local\entity\RecipeIngredientEntity.kt" @"
package com.app.recetario.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "recipe_ingredients",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("recipeId")]
)
data class RecipeIngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeId: Long,
    val name: String,
    val weightGrams: Double,
    val isFlour: Boolean = false,
    val sortOrder: Int = 0
)
"@

Save-Doc "app\src\main\java\com\app\recetario\data\local\entity\ProductionBatchEntity.kt" @"
package com.app.recetario.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "production_batches")
data class ProductionBatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceRecipeId: Long,
    val batchCode: String,
    val startDateMillis: Long,
    val unitCount: Int,
    val unitWeightGrams: Double,
    val moldUsed: String = "",
    val stepTimes: String = "",
    val processDescription: String = "",
    val bakingStages: String = "",
    val finalResultComment: String = ""
)
"@

Save-Doc "app\src\main\java\com\app\recetario\data\local\entity\ProductionIngredientEntity.kt" @"
package com.app.recetario.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "production_ingredients",
    foreignKeys = [
        ForeignKey(
            entity = ProductionBatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("batchId")]
)
data class ProductionIngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val batchId: Long,
    val name: String,
    val scaledWeightGrams: Double,
    val bakerPercent: Double
)
"@

Save-Doc "app\src\main\java\com\app\recetario\data\local\dao\RecetarioDaos.kt" @"
package com.app.recetario.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.app.recetario.data.local.entity.IngredientParameterEntity
import com.app.recetario.data.local.entity.ProductionBatchEntity
import com.app.recetario.data.local.entity.ProductionIngredientEntity
import com.app.recetario.data.local.entity.RecipeEntity
import com.app.recetario.data.local.entity.RecipeIngredientEntity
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
interface RecipeDao {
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

    @Query("DELETE FROM recipe_ingredients WHERE recipeId = :recipeId")
    suspend fun deleteIngredientsForRecipe(recipeId: Long)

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
"@

Save-Doc "app\src\main\java\com\app\recetario\data\local\AppDatabase.kt" @"
package com.app.recetario.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.app.recetario.data.local.dao.IngredientParameterDao
import com.app.recetario.data.local.dao.ProductionDao
import com.app.recetario.data.local.dao.RecipeDao
import com.app.recetario.data.local.entity.IngredientParameterEntity
import com.app.recetario.data.local.entity.ProductionBatchEntity
import com.app.recetario.data.local.entity.ProductionIngredientEntity
import com.app.recetario.data.local.entity.RecipeEntity
import com.app.recetario.data.local.entity.RecipeIngredientEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        IngredientParameterEntity::class,
        RecipeEntity::class,
        RecipeIngredientEntity::class,
        ProductionBatchEntity::class,
        ProductionIngredientEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ingredientParameterDao(): IngredientParameterDao
    abstract fun recipeDao(): RecipeDao
    abstract fun productionDao(): ProductionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "recetario_ia.db"
                )
                    .addCallback(SeedCallback(context.applicationContext))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class SeedCallback(private val context: Context) : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CoroutineScope(Dispatchers.IO).launch {
                    getInstance(context).ingredientParameterDao().insertAll(defaultParameters())
                }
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
    }
}
"@

Save-Doc "app\src\main\java\com\app\recetario\data\security\ApiKeyStore.kt" @"
package com.app.recetario.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class ApiKeyStore(context: Context) {
    private val prefs = context.getSharedPreferences("secure_prefs", Context.MODE_PRIVATE)
    private val alias = "recetario_gemini_key_alias"
    private val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    private fun getOrCreateKey(): SecretKey {
        val existing = keyStore.getKey(alias, null) as? SecretKey
        if (existing != null) return existing
        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    fun saveApiKey(apiKey: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val encrypted = Base64.encodeToString(cipher.doFinal(apiKey.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
        prefs.edit().putString("gemini_iv", iv).putString("gemini_ct", encrypted).apply()
    }

    fun readApiKey(): String? {
        val ivStr = prefs.getString("gemini_iv", null) ?: return null
        val ctStr = prefs.getString("gemini_ct", null) ?: return null
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val spec = GCMParameterSpec(128, Base64.decode(ivStr, Base64.NO_WRAP))
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), spec)
            String(cipher.doFinal(Base64.decode(ctStr, Base64.NO_WRAP)), Charsets.UTF_8)
        }.getOrNull()
    }

    fun clearApiKey() {
        prefs.edit().remove("gemini_iv").remove("gemini_ct").apply()
    }
}
"@

Save-Doc "app\src\main\java\com\app\recetario\domain\calculator\FormulationCalculator.kt" @"
package com.app.recetario.domain.calculator

import com.app.recetario.data.local.entity.IngredientParameterEntity
import com.app.recetario.data.local.entity.RecipeIngredientEntity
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
"@
Write-Host "=== Despliegue completado correctamente ===" -ForegroundColor Green