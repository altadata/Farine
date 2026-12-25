<#
.SYNOPSIS
    Genera y estructura los archivos base de la aplicación Android "Formulador Panadero AI".

.DESCRIPTION
    Este script autodocumentado automatiza la implementación inicial del proyecto Android
    construido con Kotlin, Jetpack Compose, Room y la API de Gemini. Crea la jerarquía
    de directorios, escribe las entidades y el DAO de Room, el servicio de escaneo y
    formulación en gramos, el ViewModel, las pantallas de Compose, el gestor/limpiador
    de datos de prueba borrables y registra la clave de API en local.properties.

.PARAMETER ProjectRoot
    Ruta raíz del proyecto Android. Por defecto corresponde al directorio actual (.).

.PARAMETER PackageName
    Nombre del paquete base de la aplicación. Por defecto "com.tuapp.recetario".

.PARAMETER GeminiApiKey
    Clave de API de Google AI Studio / Gemini que se guardará en local.properties.
    Si se omite, se deja un marcador de posición para completarla manualmente.

.PARAMETER IncludeTestSeed
    Interruptor que genera adicionalmente TestDatabaseSeeder.kt y el script SQL
    borrable para poblar y limpiar registros de prueba en Room/SQLite.

.PARAMETER Force
    Sobrescribe archivos existentes si ya se encuentran en la ruta destino.

.EXAMPLE
    .\Deploy-FormuladorPanaderoAI.ps1 -GeminiApiKey "AIzaSy..." -IncludeTestSeed
    Crea toda la estructura del proyecto, configura la API key y agrega el seed de prueba.

.EXAMPLE
    .\Deploy-FormuladorPanaderoAI.ps1 -WhatIf
    Muestra qué carpetas y archivos se crearían sin modificar el disco.

.NOTES
    Autor: Asistente de Desarrollo Android
    Requisitos: PowerShell 5.1+ / PowerShell 7+, Android Studio con Kotlin y KSP.
#>

[CmdletBinding(SupportsShouldProcess = $true)]
param (
    [Parameter(Mandatory = $false)]
    [ValidateNotNullOrEmpty()]
    [string]$ProjectRoot = ".",

    [Parameter(Mandatory = $false)]
    [ValidateNotNullOrEmpty()]
    [string]$PackageName = "com.tuapp.recetario",

    [Parameter(Mandatory = $false)]
    [string]$GeminiApiKey = "",

    [Parameter(Mandatory = $false)]
    [switch]$IncludeTestSeed,

    [Parameter(Mandatory = $false)]
    [switch]$Force
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

function Write-Step {
    param([string]$Message)
    Write-Host "[Formulador Panadero AI] $Message" -ForegroundColor Cyan
}

function Write-FileSafe {
    param(
        [string]$Path,
        [string]$Content
    )

    $parentDir = Split-Path -Path $Path -Parent
    if (-not [string]::IsNullOrWhiteSpace($parentDir) -and -not (Test-Path -Path $parentDir)) {
        if ($PSCmdlet.ShouldProcess($parentDir, "Crear directorio")) {
            New-Item -ItemType Directory -Path $parentDir -Force | Out-Null
        }
    }

    if ((Test-Path -Path $Path) -and (-not $Force)) {
        Write-Warning "El archivo ya existe y se omitió (usa -Force para sobrescribir): $Path"
        return
    }

    if ($PSCmdlet.ShouldProcess($Path, "Escribir archivo")) {
        Set-Content -Path $Path -Value $Content -Encoding UTF8
        Write-Host "  + Creado: $Path" -ForegroundColor Green
    }
}

# 1. Resolver rutas principales del proyecto Android
$resolvedRoot = [System.IO.Path]::GetFullPath($ProjectRoot)
$packagePath = $PackageName -replace "\.", [System.IO.Path]::DirectorySeparatorChar
$kotlinBaseDir = Join-Path -Path $resolvedRoot -ChildPath "app\src\main\java\$packagePath"

Write-Step "Raíz del proyecto: $resolvedRoot"
Write-Step "Paquete destino: $PackageName"

# 2. Configurar local.properties con GEMINI_API_KEY
$localPropsPath = Join-Path -Path $resolvedRoot -ChildPath "local.properties"
$apiKeyValue = if ([string]::IsNullOrWhiteSpace($GeminiApiKey)) { "TU_CLAVE_API_DE_GEMINI_AQUI" } else { $GeminiApiKey }

if ($PSCmdlet.ShouldProcess($localPropsPath, "Configurar GEMINI_API_KEY en local.properties")) {
    $existingLines = @()
    if (Test-Path -Path $localPropsPath) {
        $existingLines = Get-Content -Path $localPropsPath | Where-Object { $_ -notmatch "^GEMINI_API_KEY=" }
    }
    $updatedLines = @($existingLines) + "GEMINI_API_KEY=$apiKeyValue"
    Set-Content -Path $localPropsPath -Value ($updatedLines -join [Environment]::NewLine) -Encoding UTF8
    Write-Host "  + Actualizado: $localPropsPath" -ForegroundColor Green
}

# 3. Definir contenido de archivos Kotlin y SQL
$entitiesAndDaoCode = @"
package $PackageName.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "recetas")
data class RecetaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titulo: String,
    val procedimiento: String,
    val fechaCreacion: Long = System.currentTimeMillis(),
    val esPrueba: Boolean = false
)

@Entity(
    tableName = "receta_ingredientes",
    foreignKeys = [
        ForeignKey(
            entity = RecetaEntity::class,
            parentColumns = ["id"],
            childColumns = ["recetaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("recetaId")]
)
data class IngredienteRecetaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recetaId: Long,
    val nombre: String,
    val gramos: Double,
    val cantidadOriginal: String
)

@Entity(tableName = "parametros_maestros")
data class ParametroIngredienteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombreIngrediente: String,
    val porcentajeHumedad: Double,
    val porcentajeDulce: Double,
    val porcentajeGrasa: Double,
    val esPrueba: Boolean = false
)

data class RecetaConIngredientes(
    @Embedded val receta: RecetaEntity,
    @Relation(
        parentColumn = "id",
        childColumn = "recetaId"
    )
    val ingredientes: List<IngredienteRecetaEntity>
)

@Dao
interface RecetarioDao {
    @Transaction
    @Query("SELECT * FROM recetas ORDER BY fechaCreacion DESC")
    fun obtenerTodasLasRecetas(): Flow<List<RecetaConIngredientes>>

    @Transaction
    @Query("SELECT * FROM recetas WHERE id = :id")
    suspend fun obtenerRecetaPorId(id: Long): RecetaConIngredientes?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarReceta(receta: RecetaEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarIngredientes(ingredientes: List<IngredienteRecetaEntity>)

    @Query("DELETE FROM receta_ingredientes WHERE recetaId = :recetaId")
    suspend fun eliminarIngredientesDeReceta(recetaId: Long)

    @Transaction
    suspend fun guardarRecetaCompleta(receta: RecetaEntity, ingredientes: List<IngredienteRecetaEntity>): Long {
        val recetaId = insertarReceta(receta)
        eliminarIngredientesDeReceta(recetaId)
        val listaConId = ingredientes.map { it.copy(recetaId = recetaId) }
        insertarIngredientes(listaConId)
        return recetaId
    }

    @Query("SELECT * FROM parametros_maestros ORDER BY nombreIngrediente ASC")
    fun obtenerTodosLosParametros(): Flow<List<ParametroIngredienteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarParametroMaestro(parametro: ParametroIngredienteEntity)

    @Query("DELETE FROM recetas WHERE esPrueba = 1")
    suspend fun borrarRecetasDePrueba()

    @Query("DELETE FROM parametros_maestros WHERE esPrueba = 1")
    suspend fun borrarParametrosDePrueba()

    @Transaction
    suspend fun limpiarTodaLaBaseDePrueba() {
        borrarRecetasDePrueba()
        borrarParametrosDePrueba()
    }
}
"@

$geminiServiceCode = @"
package $PackageName.data.ai

import android.graphics.Bitmap
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import com.google.ai.client.generativeai.type.generationConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class IngredienteExtraidoDto(
    val nombre: String,
    val gramos: Double,
    val cantidadOriginal: String
)

@Serializable
data class RecetaEscaneadaDto(
    val titulo: String,
    val ingredientes: List<IngredienteExtraidoDto>,
    val procedimiento: String? = null
)

class GeminiRecipeService(apiKey: String) {

    private val jsonParser = Json { ignoreUnknownKeys = true }

    private val model = GenerativeModel(
        modelName = "gemini-2.5-flash",
        apiKey = apiKey,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            temperature = 0.2f
        }
    )

    suspend fun escanearYFormularReceta(bitmap: Bitmap): RecetaEscaneadaDto {
        val prompt = """
            Analiza la imagen de esta receta. Extrae el título, la lista de ingredientes y el procedimiento (si está presente).
            REGLAS ESTRICTAS:
            1. Convierte TODOS los ingredientes a GRAMOS (Double) usando densidades culinarias estándar.
            2. Conserva la medida textual original en 'cantidadOriginal'.
            3. Si la imagen NO contiene procedimiento, devuelve 'procedimiento' como "".
            Devuelve exclusivamente JSON con:
            {"titulo": "", "ingredientes": [{"nombre": "", "gramos": 0.0, "cantidadOriginal": ""}], "procedimiento": ""}
        """.trimIndent()

        val response = model.generateContent(
            content {
                image(bitmap)
                text(prompt)
            }
        )
        val raw = response.text ?: throw Exception("Respuesta vacía del modelo")
        return jsonParser.decodeFromString<RecetaEscaneadaDto>(raw)
    }

    suspend fun generarProcedimientoConIA(titulo: String, ingredientesEnGramos: List<Pair<String, Double>>): String {
        val listaTexto = ingredientesEnGramos.joinToString("\n") { "- ${it.first}: ${it.second} g" }
        val prompt = """
            Redacta un procedimiento paso a paso para "$titulo" con esta formulación exacta en gramos:
            $listaTexto
            Devuelve exclusivamente JSON: {"procedimiento": "..."}
        """.trimIndent()

        val response = model.generateContent(prompt)
        val raw = response.text ?: "{}"
        val map = jsonParser.decodeFromString>(raw)
        return map["procedimiento"] ?: "No se pudo generar el procedimiento."
    }
}
"@

$viewModelCode = @"
package $PackageName.ui

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import $PackageName.data.ai.GeminiRecipeService
import $PackageName.data.local.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class RecetaEditorUiState(
    val idRecetaActual: Long = 0,
    val titulo: String = "",
    val ingredientes: List<IngredienteRecetaEntity> = emptyList(),
    val procedimiento: String = "",
    val cargandoIA: Boolean = false,
    val mensajeEstado: String? = null
)

class RecetarioViewModel(
    private val dao: RecetarioDao,
    private val geminiService: GeminiRecipeService
) : ViewModel() {

    private val _editorState = MutableStateFlow(RecetaEditorUiState())
    val editorState: StateFlow<RecetaEditorUiState> = _editorState.asStateFlow()

    val recetasGuardadas = dao.obtenerTodasLasRecetas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val parametrosMaestros = dao.obtenerTodosLosParametros()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun procesarImagenReceta(bitmap: Bitmap) {
        viewModelScope.launch {
            _editorState.update { it.copy(cargandoIA = true, mensajeEstado = "Formulando en gramos...") }
            try {
                val res = geminiService.escanearYFormularReceta(bitmap)
                val items = res.ingredientes.map {
                    IngredienteRecetaEntity(0, it.nombre, it.gramos, it.cantidadOriginal)
                }
                _editorState.update {
                    it.copy(
                        idRecetaActual = 0,
                        titulo = res.titulo,
                        ingredientes = items,
                        procedimiento = res.procedimiento.orEmpty(),
                        cargandoIA = false,
                        mensajeEstado = "Receta formulada."
                    )
                }
            } catch (e: Exception) {
                _editorState.update { it.copy(cargandoIA = false, mensajeEstado = "Error: ${e.message}") }
            }
        }
    }

    fun buscarProcedimientoFaltanteConIA() {
        val actual = _editorState.value
        if (actual.ingredientes.isEmpty()) return
        viewModelScope.launch {
            _editorState.update { it.copy(cargandoIA = true, mensajeEstado = "Buscando procedimiento...") }
            try {
                val pares = actual.ingredientes.map { it.nombre to it.gramos }
                val pasos = geminiService.generarProcedimientoConIA(actual.titulo, pares)
                _editorState.update { it.copy(procedimiento = pasos, cargandoIA = false, mensajeEstado = "Procedimiento listo.") }
            } catch (e: Exception) {
                _editorState.update { it.copy(cargandoIA = false, mensajeEstado = "Error: ${e.message}") }
            }
        }
    }

    fun actualizarIngrediente(index: Int, nombre: String, gramos: Double) {
        _editorState.update { state ->
            val lista = state.ingredientes.toMutableList()
            if (index in lista.indices) {
                lista[index] = lista[index].copy(nombre = nombre, gramos = gramos)
            }
            state.copy(ingredientes = lista)
        }
    }

    fun agregarIngredienteManual(nombre: String, gramos: Double) {
        _editorState.update { state ->
            val nuevo = IngredienteRecetaEntity(state.idRecetaActual, nombre, gramos, "${gramos}g")
            state.copy(ingredientes = state.ingredientes + nuevo)
        }
    }

    fun eliminarIngrediente(index: Int) {
        _editorState.update { state ->
            val lista = state.ingredientes.toMutableList()
            if (index in lista.indices) lista.removeAt(index)
            state.copy(ingredientes = lista)
        }
    }

    fun actualizarProcedimiento(nuevoTexto: String) {
        _editorState.update { it.copy(procedimiento = nuevoTexto) }
    }

    fun guardarRecetaEnBD() {
        val state = _editorState.value
        if (state.titulo.isBlank()) return
        viewModelScope.launch {
            val id = dao.guardarRecetaCompleta(
                RecetaEntity(state.idRecetaActual, state.titulo, state.procedimiento),
                state.ingredientes
            )
            _editorState.update { it.copy(idRecetaActual = id, mensajeEstado = "Guardado en BD.") }
        }
    }

    fun cargarRecetaParaEditar(item: RecetaConIngredientes) {
        _editorState.update {
            RecetaEditorUiState(
                idRecetaActual = item.receta.id,
                titulo = item.receta.titulo,
                ingredientes = item.ingredientes,
                procedimiento = item.receta.procedimiento
            )
        }
    }

    fun guardarParametroMaestro(nombre: String, humedad: Double, dulce: Double, grasa: Double) {
        viewModelScope.launch {
            dao.guardarParametroMaestro(
                ParametroIngredienteEntity(
                    nombreIngrediente = nombre.trim(),
                    porcentajeHumedad = humedad,
                    porcentajeDulce = dulce,
                    porcentajeGrasa = grasa
                )
            )
        }
    }
}
"@

$testSeederCode = @"
package $PackageName.data.local

class TestDatabaseSeeder(private val dao: RecetarioDao) {

    suspend fun cargarDatosDePrueba() {
        limpiarDatosDePrueba()

        val parametros = listOf(
            ParametroIngredienteEntity(0, "Harina 000 [TEST]", 14.0, 0.0, 1.2, esPrueba = true),
            ParametroIngredienteEntity(0, "Miel [TEST]", 17.5, 82.0, 0.0, esPrueba = true),
            ParametroIngredienteEntity(0, "Azúcar [TEST]", 0.1, 100.0, 0.0, esPrueba = true),
            ParametroIngredienteEntity(0, "Aceite [TEST]", 0.0, 0.0, 100.0, esPrueba = true),
            ParametroIngredienteEntity(0, "Huevo [TEST]", 75.0, 0.5, 10.0, esPrueba = true)
        )
        parametros.forEach { dao.guardarParametroMaestro(it) }

        val recetaConPasos = RecetaEntity(
            titulo = "Galletas de Miel (Prueba)",
            procedimiento = "1. Mezclar miel, azúcar y aceite.\n2. Integrar huevo.\n3. Añadir harina, bicarbonato y sal.\n4. Hornear a 180°C.",
            esPrueba = true
        )
        val ingredientesConPasos = listOf(
            IngredienteRecetaEntity(0, "Huevo", 50.0, "1 Huevo"),
            IngredienteRecetaEntity(0, "Miel", 65.0, "65 gr Miel"),
            IngredienteRecetaEntity(0, "Azúcar", 185.0, "185 gr Azúcar"),
            IngredienteRecetaEntity(0, "Aceite", 138.0, "150 ml Aceite"),
            IngredienteRecetaEntity(0, "Harina 000", 230.0, "230 gr Harina 000"),
            IngredienteRecetaEntity(0, "Bicarbonato de Sodio", 5.0, "1 cdita"),
            IngredienteRecetaEntity(0, "Sal", 1.0, "1 pizca")
        )
        dao.guardarRecetaCompleta(recetaConPasos, ingredientesConPasos)

        val recetaSinPasos = RecetaEntity(
            titulo = "Bizcocho sin Procedimiento (Prueba)",
            procedimiento = "",
            esPrueba = true
        )
        val ingredientesSinPasos = listOf(
            IngredienteRecetaEntity(0, "Harina 000", 300.0, "300 g"),
            IngredienteRecetaEntity(0, "Azúcar", 200.0, "200 g"),
            IngredienteRecetaEntity(0, "Huevo", 150.0, "3 huevos")
        )
        dao.guardarRecetaCompleta(recetaSinPasos, ingredientesSinPasos)
    }

    suspend fun limpiarDatosDePrueba() {
        dao.limpiarTodaLaBaseDePrueba()
    }
}
"@

$cleanupSqlCode = @"
-- Borrado seguro exclusivamente de registros de prueba
PRAGMA foreign_keys = ON;
DELETE FROM recetas WHERE esPrueba = 1;
DELETE FROM parametros_maestros WHERE esPrueba = 1;
"@

# 4. Escribir archivos principales
Write-Step "Generando capas de datos y lógica..."
Write-FileSafe -Path (Join-Path $kotlinBaseDir "data\local\RecetarioEntitiesAndDao.kt") -Content $entitiesAndDaoCode
Write-FileSafe -Path (Join-Path $kotlinBaseDir "data\ai\GeminiRecipeService.kt") -Content $geminiServiceCode
Write-FileSafe -Path (Join-Path $kotlinBaseDir "ui\RecetarioViewModel.kt") -Content $viewModelCode

if ($IncludeTestSeed) {
    Write-Step "Generando base de datos de prueba borrable..."
    Write-FileSafe -Path (Join-Path $kotlinBaseDir "data\local\TestDatabaseSeeder.kt") -Content $testSeederCode
    Write-FileSafe -Path (Join-Path $resolvedRoot -ChildPath "scripts\limpiar_bd_prueba.sql") -Content $cleanupSqlCode
}

Write-Step "Proceso finalizado."