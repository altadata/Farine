# Documentación Técnica — Farine

> Documento heredado actualizado al renombrado oficial **Farine** (`com.app.farine`). La fuente de verdad vigente es `Documentos/Documentacion_Tecnica_Farine.md`.

## 1. Estructura de paquetes (Clean Architecture)

* `com.app.farine.data.local.entity`
  * `IngredientParameterEntity` (`ingredient_parameters`), `CategoryEntity`, `AdditiveEntity`, `EquivalenciaEntity`
  * `RecipeEntity` (`recipes`) con `pieceCount: Int = 1` y `unitWeightGrams: Double = 0.0`
  * `RecipeIngredientEntity` (`recipe_ingredients`)
  * `ProductionBatchEntity` (`production_batches`)
  * `ProductionIngredientEntity` (`production_ingredients`)
* `com.app.farine.data.local.dao`
  * `IngredientParameterDao`, `CategoryDao`, `AdditiveDao`, `RecipeDao`, `ProductionDao`, `EquivalenciaDao`
* `com.app.farine.data.local.AppDatabase`
  * Singleton Room (`recetario_ia.db`, versión **3**) con `MIGRATION_2_3` que agrega `pieceCount INTEGER NOT NULL DEFAULT 1` y `unitWeightGrams REAL NOT NULL DEFAULT 0.0` a `recipes`; `seedIfEmpty` precarga parámetros, categorías y aditivos base.
* `com.app.farine.data.security.ApiKeyStore`
  * Cifrado simétrico **AES-256 GCM** utilizando `AndroidKeyStore` (alias `recetario_gemini_key_alias`).
* `com.app.farine.domain.calculator.FormulationCalculator`
  * Funciones puras `normalizeName`, `calculateMetrics` y `scaleRecipe`.
* `com.app.farine.ui.RecetarioApp`
  * Interfaz Jetpack Compose + Material 3 con `ModalNavigationDrawer`, Dashboard, Ingredientes (opción antes llamada Parámetros), Configuración, Equivalencias, Prefermentos, Utilitarios y Ayuda (panel derecho), con detector de triple toque para QA.

## 2. Nombres históricos conservados
- Archivo Room: `recetario_ia.db`.
- Alias de clave: `recetario_gemini_key_alias`.
- Las referencias a "Recetario IA" o `com.app.recetario` corresponden a la etapa previa al renombrado a **Farine**.

## 3. Auditoría SQLite
- Extraer `recetario_ia.db`, `-wal` y `-shm` con `run-as com.app.farine`, consolidar con `PRAGMA wal_checkpoint(TRUNCATE);` y ejecutar `scripts/auditar_recetario_ia.sql` (incluye `PRAGMA foreign_key_check;` y verificación de `orphan_recipes = 0` y `duplicate_title_groups = 0`).
