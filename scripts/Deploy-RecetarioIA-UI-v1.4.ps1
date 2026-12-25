param([string]$ProjectRoot = "C:\DESARROLLOS\ANDROID\Recetario")
$ErrorActionPreference = "Stop"
Write-Host "=== Actualizando Recetario IA a v1.4 (Categorias y Aditivos) ===" -ForegroundColor Cyan

function Save-Utf8([string]$rel, [string]$text) {
    $p = Join-Path $ProjectRoot $rel
    $dir = Split-Path $p -Parent
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    [System.IO.File]::WriteAllText($p, $text, [System.Text.UTF8Encoding]::new($false))
    Write-Host "  [OK] $rel" -ForegroundColor DarkGray
}

# 1. Prompt Maestro actualizado (v1.4)
Save-Utf8 "docs\prompt-maestro-recetario-ia.md" "# Prompt Maestro - Recetario IA (v1.4)`n`n- UI: Jetpack Compose + Material 3 (Dashboard, Drawer, Categorias, Aditivos, Parametros, Configuracion).`n- BD: Room v2 + KSP (pesos en gramos).`n- Categorias: nombre, fatMin/Max, sweetMin/Max, saltMin/Max, hydrationMin/Max. Precarga: Galletas, Bizcochos, Ponques, Pudines, Panes de campo, Masa brioche, Masa de hojaldre.`n- Aditivos: whoCode, name, function, recommendations, minPctPerKg, maxPctPerKg. Validacion contra rangos OMS/Codex.`n- CRUD con doble toque (Modificar / Eliminar) en Parametros, Categorias y Aditivos.`n- QA: 3 toques en Configuracion para borrar/reiniciar BD.`n"

# 2. Nuevas entidades Room
Save-Utf8 "app\src\main\java\com\app\recetario\data\local\entity\CategoryEntity.kt" @"
package com.app.recetario.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val minFatPct: Double = 0.0,
    val maxFatPct: Double = 100.0,
    val minSweetPct: Double = 0.0,
    val maxSweetPct: Double = 100.0,
    val minSaltPct: Double = 0.0,
    val maxSaltPct: Double = 10.0,
    val minHydrationPct: Double = 0.0,
    val maxHydrationPct: Double = 120.0
)
"@

Save-Utf8 "app\src\main\java\com\app\recetario\data\local\entity\AdditiveEntity.kt" @"
package com.app.recetario.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "additives",
    indices = [Index(value = ["name"], unique = true)]
)
data class AdditiveEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val whoCode: String = "",
    val name: String,
    val function: String = "",
    val recommendations: String = "",
    val minPctPerKg: Double = 0.0,
    val maxPctPerKg: Double = 0.0
)
"@

# 3. DAOs actualizados
Save-Utf8 "app\src\main\java\com\app\recetario\data\local\dao\RecetarioDaos.kt" @"
package com.app.recetario.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.app.recetario.data.local.entity.AdditiveEntity
import com.app.recetario.data.local.entity.CategoryEntity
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
interface CategoryDao {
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

# 4. AppDatabase v2 con catalogos iniciales
Save-Utf8 "app\src\main\java\com\app\recetario\data\local\AppDatabase.kt" @"
package com.app.recetario.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.app.recetario.data.local.dao.AdditiveDao
import com.app.recetario.data.local.dao.CategoryDao
import com.app.recetario.data.local.dao.IngredientParameterDao
import com.app.recetario.data.local.dao.ProductionDao
import com.app.recetario.data.local.dao.RecipeDao
import com.app.recetario.data.local.entity.AdditiveEntity
import com.app.recetario.data.local.entity.CategoryEntity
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
        CategoryEntity::class,
        AdditiveEntity::class,
        RecipeEntity::class,
        RecipeIngredientEntity::class,
        ProductionBatchEntity::class,
        ProductionIngredientEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ingredientParameterDao(): IngredientParameterDao
    abstract fun categoryDao(): CategoryDao
    abstract fun additiveDao(): AdditiveDao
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
                    .fallbackToDestructiveMigration()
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
                    val appDb = getInstance(context)
                    appDb.ingredientParameterDao().insertAll(defaultParameters())
                    appDb.categoryDao().insertAll(defaultCategories())
                    appDb.additiveDao().insertAll(defaultAdditives())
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
"@

# 5. UI RecetarioApp.kt con Categorias y Aditivos
Save-Utf8 "app\src\main\java\com\app\recetario\ui\RecetarioApp.kt" @"
package com.app.recetario.ui

import android.app.Activity
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.app.recetario.data.local.AppDatabase
import com.app.recetario.data.local.entity.AdditiveEntity
import com.app.recetario.data.local.entity.CategoryEntity
import com.app.recetario.data.local.entity.IngredientParameterEntity
import com.app.recetario.data.security.ApiKeyStore
import com.app.recetario.domain.calculator.FormulationCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Screen { HOME, CATEGORIES, ADDITIVES, PARAMETERS, SETTINGS, MODULE_PLACEHOLDER }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecetarioApp() {
    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    val apiKeyStore = remember { ApiKeyStore(context) }
    val parameters by db.ingredientParameterDao().observeAll().collectAsState(initial = emptyList())
    val categories by db.categoryDao().observeAll().collectAsState(initial = emptyList())
    val additives by db.additiveDao().observeAll().collectAsState(initial = emptyList())

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var currentScreen by remember { mutableStateOf(Screen.HOME) }
    var moduleTitle by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    // Estado de triple toque (QA) sobre el icono de Configuracion
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapMillis by remember { mutableLongStateOf(0L) }
    var showWipeDialog by remember { mutableStateOf(false) }

    val onSettingsIconTap: () -> Unit = {
        val now = System.currentTimeMillis()
        tapCount = if (now - lastTapMillis <= 1200L) tapCount + 1 else 1
        lastTapMillis = now
        currentScreen = Screen.SETTINGS
        if (tapCount >= 3) {
            tapCount = 0
            showWipeDialog = true
        }
    }

    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { showWipeDialog = false },
            title = { Text("Borrar base de datos (QA)") },
            text = { Text("Detectamos 3 toques en Configuracion. Esto eliminara recetas, lotes, categorias, aditivos y parametros, y recargara los catalogos base.") },
            confirmButton = {
                TextButton(onClick = {
                    showWipeDialog = false
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            db.clearAllTables()
                            db.ingredientParameterDao().insertAll(AppDatabase.defaultParameters())
                            db.categoryDao().insertAll(AppDatabase.defaultCategories())
                            db.additiveDao().insertAll(AppDatabase.defaultAdditives())
                        }
                        statusMessage = "Base de datos reiniciada con catalogos base."
                    }
                }) { Text("Borrar y reiniciar") }
            },
            dismissButton = {
                TextButton(onClick = { showWipeDialog = false }) { Text("Cancelar") }
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Text("Recetario IA", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(16.dp))
                NavigationDrawerItem(
                    label = { Text("Home") },
                    selected = currentScreen == Screen.HOME,
                    onClick = { currentScreen = Screen.HOME; scope.launch { drawerState.close() } }
                )
                NavigationDrawerItem(
                    label = { Text("Categorias") },
                    selected = currentScreen == Screen.CATEGORIES,
                    onClick = { currentScreen = Screen.CATEGORIES; scope.launch { drawerState.close() } }
                )
                NavigationDrawerItem(
                    label = { Text("Aditivos") },
                    selected = currentScreen == Screen.ADDITIVES,
                    onClick = { currentScreen = Screen.ADDITIVES; scope.launch { drawerState.close() } }
                )
                NavigationDrawerItem(
                    label = { Text("Parametros") },
                    selected = currentScreen == Screen.PARAMETERS,
                    onClick = { currentScreen = Screen.PARAMETERS; scope.launch { drawerState.close() } }
                )
                NavigationDrawerItem(
                    label = { Text("Configuracion") },
                    selected = currentScreen == Screen.SETTINGS,
                    onClick = { currentScreen = Screen.SETTINGS; scope.launch { drawerState.close() } }
                )
                NavigationDrawerItem(
                    label = { Text("Salir") },
                    selected = false,
                    onClick = { (context as? Activity)?.finish() }
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            when (currentScreen) {
                                Screen.HOME -> "Recetario IA"
                                Screen.CATEGORIES -> "Categorias"
                                Screen.ADDITIVES -> "Aditivos (OMS)"
                                Screen.PARAMETERS -> "Parametros de Ingredientes"
                                Screen.SETTINGS -> "Configuracion"
                                Screen.MODULE_PLACEHOLDER -> moduleTitle
                            }
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu")
                        }
                    },
                    actions = {
                        IconButton(onClick = onSettingsIconTap) {
                            Icon(Icons.Default.Settings, contentDescription = "Configuracion (3 toques QA)")
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                statusMessage?.let { msg ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(msg, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
                    }
                }

                when (currentScreen) {
                    Screen.HOME -> DashboardContent(
                        parameterCount = parameters.size,
                        categoryCount = categories.size,
                        additiveCount = additives.size,
                        onOpenModule = { title ->
                            moduleTitle = title
                            currentScreen = Screen.MODULE_PLACEHOLDER
                        },
                        onOpenParameters = { currentScreen = Screen.PARAMETERS }
                    )
                    Screen.CATEGORIES -> CategoriesScreen(
                        items = categories,
                        onSave = { item ->
                            scope.launch(Dispatchers.IO) { db.categoryDao().upsert(item) }
                            statusMessage = "Categoria guardada: ${item.name}"
                        },
                        onUpdate = { item ->
                            scope.launch(Dispatchers.IO) { db.categoryDao().upsert(item) }
                            statusMessage = "Categoria actualizada: ${item.name}"
                        },
                        onDelete = { item ->
                            scope.launch(Dispatchers.IO) { db.categoryDao().delete(item) }
                            statusMessage = "Categoria eliminada: ${item.name}"
                        }
                    )
                    Screen.ADDITIVES -> AdditivesScreen(
                        items = additives,
                        onSave = { item ->
                            scope.launch(Dispatchers.IO) { db.additiveDao().upsert(item) }
                            statusMessage = "Aditivo guardado: ${item.name}"
                        },
                        onUpdate = { item ->
                            scope.launch(Dispatchers.IO) { db.additiveDao().upsert(item) }
                            statusMessage = "Aditivo actualizado: ${item.name}"
                        },
                        onDelete = { item ->
                            scope.launch(Dispatchers.IO) { db.additiveDao().delete(item) }
                            statusMessage = "Aditivo eliminado: ${item.name}"
                        }
                    )
                    Screen.PARAMETERS -> ParametersScreen(
                        items = parameters,
                        onSave = { item ->
                            scope.launch(Dispatchers.IO) { db.ingredientParameterDao().upsert(item) }
                            statusMessage = "Parametro guardado: ${item.name}"
                        },
                        onUpdate = { item ->
                            scope.launch(Dispatchers.IO) { db.ingredientParameterDao().upsert(item) }
                            statusMessage = "Parametro actualizado: ${item.name}"
                        },
                        onDelete = { item ->
                            scope.launch(Dispatchers.IO) { db.ingredientParameterDao().delete(item) }
                            statusMessage = "Parametro eliminado: ${item.name}"
                        }
                    )
                    Screen.SETTINGS -> SettingsScreen(
                        apiKeyStore = apiKeyStore,
                        onSaved = { statusMessage = it }
                    )
                    Screen.MODULE_PLACEHOLDER -> {
                        Text("Modulo '$moduleTitle' listo para conectar con Room y Gemini (gemini-2.5-flash).")
                        Button(onClick = { currentScreen = Screen.HOME }) { Text("Volver al Dashboard") }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardContent(
    parameterCount: Int,
    categoryCount: Int,
    additiveCount: Int,
    onOpenModule: (String) -> Unit,
    onOpenParameters: () -> Unit
) {
    Text("Dashboard", style = MaterialTheme.typography.headlineSmall)
    Text(
        "Parametros: $parameterCount | Categorias: $categoryCount | Aditivos: $additiveCount",
        style = MaterialTheme.typography.bodyMedium
    )
    Spacer(Modifier.height(4.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(onClick = { onOpenModule("Escanear") }, modifier = Modifier.weight(1f)) { Text("Escanear") }
        Button(onClick = { onOpenModule("Nueva") }, modifier = Modifier.weight(1f)) { Text("Nueva") }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(onClick = { onOpenModule("Agregar") }, modifier = Modifier.weight(1f)) { Text("Agregar") }
        Button(onClick = { onOpenModule("Buscar") }, modifier = Modifier.weight(1f)) { Text("Buscar") }
    }
    TextButton(onClick = onOpenParameters) { Text("Administrar parametros de ingredientes") }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CategoriesScreen(
    items: List<CategoryEntity>,
    onSave: (CategoryEntity) -> Unit,
    onUpdate: (CategoryEntity) -> Unit,
    onDelete: (CategoryEntity) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var minFat by remember { mutableStateOf("0") }
    var maxFat by remember { mutableStateOf("40") }
    var minSweet by remember { mutableStateOf("0") }
    var maxSweet by remember { mutableStateOf("35") }
    var minSalt by remember { mutableStateOf("0") }
    var maxSalt by remember { mutableStateOf("2") }
    var minHyd by remember { mutableStateOf("40") }
    var maxHyd by remember { mutableStateOf("80") }

    var editingItem by remember { mutableStateOf<CategoryEntity?>(null) }
    var menuExpandedId by remember { mutableStateOf<Long?>(null) }
    var pendingDelete by remember { mutableStateOf<CategoryEntity?>(null) }

    val clearFields: () -> Unit = {
        name = ""
        minFat = "0"; maxFat = "40"
        minSweet = "0"; maxSweet = "35"
        minSalt = "0"; maxSalt = "2"
        minHyd = "40"; maxHyd = "80"
        editingItem = null
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar categoria") },
            text = { Text("¿Seguro que deseas eliminar '${item.name}'?") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(item)
                    if (editingItem?.id == item.id) clearFields()
                    pendingDelete = null
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") } }
        )
    }

    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre de la categoria") }, modifier = Modifier.fillMaxWidth())
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(value = minFat, onValueChange = { minFat = it }, label = { Text("Grasa min%") }, modifier = Modifier.weight(1f))
        OutlinedTextField(value = maxFat, onValueChange = { maxFat = it }, label = { Text("Grasa max%") }, modifier = Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(value = minSweet, onValueChange = { minSweet = it }, label = { Text("Dulce min%") }, modifier = Modifier.weight(1f))
        OutlinedTextField(value = maxSweet, onValueChange = { maxSweet = it }, label = { Text("Dulce max%") }, modifier = Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(value = minSalt, onValueChange = { minSalt = it }, label = { Text("Sal min%") }, modifier = Modifier.weight(1f))
        OutlinedTextField(value = maxSalt, onValueChange = { maxSalt = it }, label = { Text("Sal max%") }, modifier = Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(value = minHyd, onValueChange = { minHyd = it }, label = { Text("Hidrat. min%") }, modifier = Modifier.weight(1f))
        OutlinedTextField(value = maxHyd, onValueChange = { maxHyd = it }, label = { Text("Hidrat. max%") }, modifier = Modifier.weight(1f))
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (editingItem == null) {
            Button(onClick = {
                val clean = name.trim()
                if (clean.isNotEmpty()) {
                    onSave(
                        CategoryEntity(
                            name = clean,
                            minFatPct = minFat.toDoubleOrNull() ?: 0.0,
                            maxFatPct = maxFat.toDoubleOrNull() ?: 100.0,
                            minSweetPct = minSweet.toDoubleOrNull() ?: 0.0,
                            maxSweetPct = maxSweet.toDoubleOrNull() ?: 100.0,
                            minSaltPct = minSalt.toDoubleOrNull() ?: 0.0,
                            maxSaltPct = maxSalt.toDoubleOrNull() ?: 10.0,
                            minHydrationPct = minHyd.toDoubleOrNull() ?: 0.0,
                            maxHydrationPct = maxHyd.toDoubleOrNull() ?: 120.0
                        )
                    )
                    clearFields()
                }
            }) { Text("Guardar categoria") }
        } else {
            Button(onClick = {
                val current = editingItem ?: return@Button
                val clean = name.trim()
                if (clean.isNotEmpty()) {
                    onUpdate(
                        current.copy(
                            name = clean,
                            minFatPct = minFat.toDoubleOrNull() ?: 0.0,
                            maxFatPct = maxFat.toDoubleOrNull() ?: 100.0,
                            minSweetPct = minSweet.toDoubleOrNull() ?: 0.0,
                            maxSweetPct = maxSweet.toDoubleOrNull() ?: 100.0,
                            minSaltPct = minSalt.toDoubleOrNull() ?: 0.0,
                            maxSaltPct = maxSalt.toDoubleOrNull() ?: 10.0,
                            minHydrationPct = minHyd.toDoubleOrNull() ?: 0.0,
                            maxHydrationPct = maxHyd.toDoubleOrNull() ?: 120.0
                        )
                    )
                    clearFields()
                }
            }) { Text("Actualizar registro") }
            OutlinedButton(onClick = clearFields) { Text("Cancelar") }
        }
    }

    Text("Doble toque sobre una categoria para modificar o eliminar.", style = MaterialTheme.typography.bodySmall)

    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(items, key = { it.id }) { c ->
            Box(modifier = Modifier.fillMaxWidth()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(onClick = {}, onDoubleClick = { menuExpandedId = c.id })
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(c.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "G:${c.minFatPct}-${c.maxFatPct}%  D:${c.minSweetPct}-${c.maxSweetPct}%  S:${c.minSaltPct}-${c.maxSaltPct}%  H:${c.minHydrationPct}-${c.maxHydrationPct}%",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                DropdownMenu(expanded = menuExpandedId == c.id, onDismissRequest = { menuExpandedId = null }) {
                    DropdownMenuItem(text = { Text("Modificar") }, onClick = {
                        menuExpandedId = null
                        editingItem = c
                        name = c.name
                        minFat = c.minFatPct.toString(); maxFat = c.maxFatPct.toString()
                        minSweet = c.minSweetPct.toString(); maxSweet = c.maxSweetPct.toString()
                        minSalt = c.minSaltPct.toString(); maxSalt = c.maxSaltPct.toString()
                        minHyd = c.minHydrationPct.toString(); maxHyd = c.maxHydrationPct.toString()
                    })
                    DropdownMenuItem(text = { Text("Eliminar") }, onClick = {
                        menuExpandedId = null
                        pendingDelete = c
                    })
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AdditivesScreen(
    items: List<AdditiveEntity>,
    onSave: (AdditiveEntity) -> Unit,
    onUpdate: (AdditiveEntity) -> Unit,
    onDelete: (AdditiveEntity) -> Unit
) {
    var whoCode by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var function by remember { mutableStateOf("") }
    var recommendations by remember { mutableStateOf("") }
    var minPct by remember { mutableStateOf("0") }
    var maxPct by remember { mutableStateOf("0.5") }

    var editingItem by remember { mutableStateOf<AdditiveEntity?>(null) }
    var menuExpandedId by remember { mutableStateOf<Long?>(null) }
    var pendingDelete by remember { mutableStateOf<AdditiveEntity?>(null) }

    val clearFields: () -> Unit = {
        whoCode = ""; name = ""; function = ""; recommendations = ""; minPct = "0"; maxPct = "0.5"
        editingItem = null
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar aditivo") },
            text = { Text("¿Seguro que deseas eliminar '${item.name}'?") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(item)
                    if (editingItem?.id == item.id) clearFields()
                    pendingDelete = null
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") } }
        )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(value = whoCode, onValueChange = { whoCode = it }, label = { Text("Cod. OMS") }, modifier = Modifier.weight(1f))
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre del aditivo") }, modifier = Modifier.weight(2f))
    }
    OutlinedTextField(value = function, onValueChange = { function = it }, label = { Text("Funcion") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = recommendations, onValueChange = { recommendations = it }, label = { Text("Recomendaciones y buenas practicas") }, modifier = Modifier.fillMaxWidth())
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(value = minPct, onValueChange = { minPct = it }, label = { Text("Min % / kg") }, modifier = Modifier.weight(1f))
        OutlinedTextField(value = maxPct, onValueChange = { maxPct = it }, label = { Text("Max % / kg") }, modifier = Modifier.weight(1f))
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (editingItem == null) {
            Button(onClick = {
                val clean = name.trim()
                if (clean.isNotEmpty()) {
                    onSave(
                        AdditiveEntity(
                            whoCode = whoCode.trim(),
                            name = clean,
                            function = function.trim(),
                            recommendations = recommendations.trim(),
                            minPctPerKg = minPct.toDoubleOrNull() ?: 0.0,
                            maxPctPerKg = maxPct.toDoubleOrNull() ?: 0.0
                        )
                    )
                    clearFields()
                }
            }) { Text("Guardar aditivo") }
        } else {
            Button(onClick = {
                val current = editingItem ?: return@Button
                val clean = name.trim()
                if (clean.isNotEmpty()) {
                    onUpdate(
                        current.copy(
                            whoCode = whoCode.trim(),
                            name = clean,
                            function = function.trim(),
                            recommendations = recommendations.trim(),
                            minPctPerKg = minPct.toDoubleOrNull() ?: 0.0,
                            maxPctPerKg = maxPct.toDoubleOrNull() ?: 0.0
                        )
                    )
                    clearFields()
                }
            }) { Text("Actualizar registro") }
            OutlinedButton(onClick = clearFields) { Text("Cancelar") }
        }
    }

    Text("Doble toque sobre un aditivo para modificar o eliminar.", style = MaterialTheme.typography.bodySmall)

    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(items, key = { it.id }) { a ->
            Box(modifier = Modifier.fillMaxWidth()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(onClick = {}, onDoubleClick = { menuExpandedId = a.id })
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            if (a.whoCode.isNotBlank()) "[${a.whoCode}] ${a.name}" else a.name,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text("${a.function}  |  Rango: ${a.minPctPerKg}% - ${a.maxPctPerKg}% / kg", style = MaterialTheme.typography.bodySmall)
                        if (a.recommendations.isNotBlank()) {
                            Text(a.recommendations, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                DropdownMenu(expanded = menuExpandedId == a.id, onDismissRequest = { menuExpandedId = null }) {
                    DropdownMenuItem(text = { Text("Modificar") }, onClick = {
                        menuExpandedId = null
                        editingItem = a
                        whoCode = a.whoCode; name = a.name
                        function = a.function; recommendations = a.recommendations
                        minPct = a.minPctPerKg.toString(); maxPct = a.maxPctPerKg.toString()
                    })
                    DropdownMenuItem(text = { Text("Eliminar") }, onClick = {
                        menuExpandedId = null
                        pendingDelete = a
                    })
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ParametersScreen(
    items: List<IngredientParameterEntity>,
    onSave: (IngredientParameterEntity) -> Unit,
    onUpdate: (IngredientParameterEntity) -> Unit,
    onDelete: (IngredientParameterEntity) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var liquid by remember { mutableStateOf("0") }
    var sweet by remember { mutableStateOf("0") }
    var salt by remember { mutableStateOf("0") }
    var fat by remember { mutableStateOf("0") }
    var isDry by remember { mutableStateOf(false) }
    var useDecimals by remember { mutableStateOf(false) }

    var editingItem by remember { mutableStateOf<IngredientParameterEntity?>(null) }
    var menuExpandedId by remember { mutableStateOf<Long?>(null) }
    var pendingDelete by remember { mutableStateOf<IngredientParameterEntity?>(null) }

    val clearFields: () -> Unit = {
        name = ""; liquid = "0"; sweet = "0"; salt = "0"; fat = "0"
        isDry = false; useDecimals = false; editingItem = null
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar ingrediente") },
            text = { Text("¿Seguro que deseas eliminar los parametros de '${item.name}'?") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(item)
                    if (editingItem?.id == item.id) clearFields()
                    pendingDelete = null
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") } }
        )
    }

    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Ingrediente") }, modifier = Modifier.fillMaxWidth())
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = liquid, onValueChange = { liquid = it }, label = { Text("Liq %") }, modifier = Modifier.weight(1f))
        OutlinedTextField(value = sweet, onValueChange = { sweet = it }, label = { Text("Dulce %") }, modifier = Modifier.weight(1f))
        OutlinedTextField(value = salt, onValueChange = { salt = it }, label = { Text("Sal %") }, modifier = Modifier.weight(1f))
        OutlinedTextField(value = fat, onValueChange = { fat = it }, label = { Text("Grasa %") }, modifier = Modifier.weight(1f))
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = isDry, onCheckedChange = { isDry = it })
        Text("Seco (hidratacion)", modifier = Modifier.clickable { isDry = !isDry })
        Spacer(Modifier.padding(horizontal = 8.dp))
        Checkbox(checked = useDecimals, onCheckedChange = { useDecimals = it })
        Text("Decimales", modifier = Modifier.clickable { useDecimals = !useDecimals })
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (editingItem == null) {
            Button(onClick = {
                val clean = name.trim()
                if (clean.isNotEmpty()) {
                    onSave(
                        IngredientParameterEntity(
                            name = clean,
                            normalizedName = FormulationCalculator.normalizeName(clean),
                            liquidPct = (liquid.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
                            sweetPct = (sweet.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
                            saltPct = (salt.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
                            fatPct = (fat.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
                            isDry = isDry,
                            useDecimals = useDecimals
                        )
                    )
                    clearFields()
                }
            }) { Text("Guardar parametro") }
        } else {
            Button(onClick = {
                val current = editingItem ?: return@Button
                val clean = name.trim()
                if (clean.isNotEmpty()) {
                    onUpdate(
                        current.copy(
                            name = clean,
                            normalizedName = FormulationCalculator.normalizeName(clean),
                            liquidPct = (liquid.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
                            sweetPct = (sweet.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
                            saltPct = (salt.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
                            fatPct = (fat.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
                            isDry = isDry,
                            useDecimals = useDecimals
                        )
                    )
                    clearFields()
                }
            }) { Text("Actualizar registro") }
            OutlinedButton(onClick = clearFields) { Text("Cancelar") }
        }
    }

    Text("Doble toque sobre un ingrediente para modificar o eliminar.", style = MaterialTheme.typography.bodySmall)

    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(items, key = { it.id }) { p ->
            Box(modifier = Modifier.fillMaxWidth()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(onClick = {}, onDoubleClick = { menuExpandedId = p.id })
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(p.name, style = MaterialTheme.typography.titleSmall)
                            Text("L:${p.liquidPct}% D:${p.sweetPct}% S:${p.saltPct}% G:${p.fatPct}%", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(if (p.isDry) "SECO" else "NO SECO")
                    }
                }
                DropdownMenu(expanded = menuExpandedId == p.id, onDismissRequest = { menuExpandedId = null }) {
                    DropdownMenuItem(text = { Text("Modificar") }, onClick = {
                        menuExpandedId = null
                        editingItem = p
                        name = p.name
                        liquid = p.liquidPct.toString()
                        sweet = p.sweetPct.toString()
                        salt = p.saltPct.toString()
                        fat = p.fatPct.toString()
                        isDry = p.isDry
                        useDecimals = p.useDecimals
                    })
                    DropdownMenuItem(text = { Text("Eliminar") }, onClick = {
                        menuExpandedId = null
                        pendingDelete = p
                    })
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    apiKeyStore: ApiKeyStore,
    onSaved: (String) -> Unit
) {
    var apiKey by remember { mutableStateOf(apiKeyStore.readApiKey().orEmpty()) }
    var useMetricKg by remember { mutableStateOf(false) }
    var useFahrenheit by remember { mutableStateOf(false) }

    Text("Unidades y escalas", style = MaterialTheme.typography.titleMedium)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text("Peso en kg (si no: gramos)")
        Switch(checked = useMetricKg, onCheckedChange = { useMetricKg = it })
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text("Temperatura en °F (si no: °C)")
        Switch(checked = useFahrenheit, onCheckedChange = { useFahrenheit = it })
    }

    OutlinedTextField(
        value = apiKey,
        onValueChange = { apiKey = it },
        label = { Text("Gemini API Key (opcional, gemini-2.5-flash)") },
        modifier = Modifier.fillMaxWidth()
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = {
            if (apiKey.isBlank()) {
                apiKeyStore.clearApiKey()
                onSaved("API Key eliminada.")
            } else {
                apiKeyStore.saveApiKey(apiKey.trim())
                onSaved("API Key cifrada en Android Keystore.")
            }
        }) { Text("Guardar clave") }
    }
    Text("Tip QA: pulsa 3 veces el icono de engrane arriba para borrar/reiniciar la BD.", style = MaterialTheme.typography.bodySmall)
}
"@

Write-Host "=== Recetario IA v1.4 desplegado ===" -ForegroundColor Green