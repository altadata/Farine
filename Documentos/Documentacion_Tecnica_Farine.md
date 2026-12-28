# Documentación Técnica — Farine

Actualizado: 2026-12-27

## 1. Identidad y renombrado
- **Aplicación / asistente:** Farine.
- **Paquete:** `com.app.farine` (actividad principal `com.app.farine/.MainActivity`).
- **Renombrado:** la app y la documentación pasan a denominarse **Farine**; las referencias a "Recetario IA" o `com.app.recetario` son históricas. Se conservan por compatibilidad el archivo Room `recetario_ia.db` y el alias `recetario_gemini_key_alias` de `ApiKeyStore`.
- **Esquema de referencia:** Room v3 (`version = 3`), migración `MIGRATION_2_3`.

## 2. Estructura de paquetes
- `com.app.farine.data.local.entity`
  - `IngredientParameterEntity` (`ingredient_parameters`)
  - `CategoryEntity`, `AdditiveEntity`
  - `RecipeEntity` (`recipes`) con `pieceCount` y `unitWeightGrams`
  - `RecipeIngredientEntity` (`recipe_ingredients`)
  - `ProductionBatchEntity` (`production_batches`) y `ProductionIngredientEntity` (`production_ingredients`)
  - `EquivalenciaEntity`
- `com.app.farine.data.local.dao`
  - `IngredientParameterDao`, `CategoryDao`, `AdditiveDao`, `RecipeDao`, `ProductionDao`, `EquivalenciaDao`
- `com.app.farine.data.local.AppDatabase`
  - Singleton Room sobre `recetario_ia.db`, `version = 3`, con `MIGRATION_2_3` y `fallbackToDestructiveMigration(dropAllTables = true)`.
- `com.app.farine.data.local.RecipeMergeHelper`
- `com.app.farine.data.security.ApiKeyStore`
  - Cifrado simétrico **AES-256 GCM** con `AndroidKeyStore` (alias `recetario_gemini_key_alias`).
- `com.app.farine.domain.calculator.FormulationCalculator`
  - Funciones puras `normalizeName`, `calculateMetrics` y `scaleRecipe`.
- `com.app.farine.ui`
  - `RecetarioApp` (Jetpack Compose + Material 3, `ModalNavigationDrawer`, dashboard, paneles y menú).
  - `NewRecipeScreen`, `HomeFlowIntegration`, `RecipePersistenceBridge`, `RecipeSavePolicy`, `DraftValidation`.
  - `RecipeReportDrawer`, `RecipeReportPdfExporter`, `EquivalenciasScreen`, pantallas de búsqueda, foto/escaneo, adjuntos y galería.

## 3. Encabezado de receta (cantidad de piezas y peso unitario)
- **Cantidad de piezas (`pieceCount`):** unidades a producir. Entero `> 0`; la UI solo acepta dígitos. En borrador nuevo inicia vacío; en persistencia un valor vacío/inválido cae a `1`.
- **Peso unitario (`unitWeightGrams`):** gramos por unidad. Decimal flexible (acepta `.` o `,`), `> 0.0`; en borrador nuevo inicia vacío y en persistencia un valor vacío/inválido cae a `0.0`.
- **Modelo:** `RecipeEntity.pieceCount: Int = 1` y `RecipeEntity.unitWeightGrams: Double = 0.0`; `NewRecipeDraftState` y `RecipeSummaryUi` usan `String` para edición.
- **Migración `2 -> 3`:** agrega a `recipes` las columnas `pieceCount INTEGER NOT NULL DEFAULT 1` y `unitWeightGrams REAL NOT NULL DEFAULT 0.0`.
- **Flujo:** `NewRecipeScreen.kt` captura ambos campos; `RecipePersistenceBridge.kt` los parsea y guarda en alta y edición (`parsePieceCount`, `parseUnitWeightGrams`); `RecetarioApp.kt` los reabre en el editor; `HomeFlowIntegration.kt` los preserva al guardar la receta en curso antes de limpiar el editor. Un borrador en blanco no se persiste.

## 4. Auditoría SQLite (Android 13, WAL)
- Extraer `recetario_ia.db`, `recetario_ia.db-wal` y `recetario_ia.db-shm` vía `run-as com.app.farine` hacia `cache/` usando copia binaria.
- Consolidar con `PRAGMA wal_checkpoint(TRUNCATE);` antes de consultar.
- Ejecutar `scripts/auditar_recetario_ia.sql` (endurecido en commit `2d40cd6`): `PRAGMA foreign_key_check;` inicial, resumen con `total_recipes`, `total_ingredients`, `orphan_recipes = 0` y `duplicate_title_groups = 0` (normalizando con `LOWER(TRIM(COALESCE(title, '')))` y excluyendo títulos vacíos), más listados de huérfanas y duplicados.

## 5. Estado de compilación, pruebas y brechas
- Compilación y pruebas: `gradlew.bat testDebugUnitTest assembleDebug` → **BUILD SUCCESSFUL** (según `Documentos/Informe_QA.md`).
- `FarineRecipeFlowTest`: cubre `parsePieceCount` (entero positivo; rechaza vacío/0/negativo/no numérico), `parseUnitWeightGrams` (decimal con punto o coma; rechaza vacío/0/negativo/no numérico), guardado de receta activa y reseteo de encabezado (`pieceCount = ""`, `unitWeightGrams = ""`) en `prepareNewRecipeFromDashboard`.
- Limpieza del editor: `key(editorResetNonce, homeFlow.draft.loadedRecipeId)` y `createFreshRecipeDraft` reinician ingredientes, preparaciones, pasos y campos de encabezado.
- **Brechas vigentes:** `Screen.PREFERMENTOS` y `Screen.UTILITARIOS` son placeholders (falta conectar `PrefermentosScreen` y `UtilitariosScreen`); `showHelpInReportDrawer` se activa en Ayuda pero no se consume en el contenido del panel derecho; queda pendiente confirmar en la BD viva v3 del dispositivo las columnas nuevas y `PRAGMA foreign_key_check`.
