# Documentación Técnica — Recetario IA (v1.2)

## 1. Estructura de paquetes (Clean Architecture)

* `com.app.recetario.data.local.entity`
  * `IngredientParameterEntity` (`ingredient_parameters`)
  * `RecipeEntity` (`recipes`)
  * `RecipeIngredientEntity` (`recipe_ingredients`)
  * `ProductionBatchEntity` (`production_batches`)
  * `ProductionIngredientEntity` (`production_ingredients`)
* `com.app.recetario.data.local.dao`
  * `IngredientParameterDao`, `RecipeDao`, `ProductionDao`
* `com.app.recetario.data.local.AppDatabase`
  * Singleton Room (`recetario_ia.db`, versión 1) con `SeedCallback` para precargar 10 ingredientes base en `onCreate`.
* `com.app.recetario.data.security.ApiKeyStore`
  * Cifrado simétrico **AES-256 GCM** utilizando `AndroidKeyStore` (alias `recetario_gemini_key_alias`).
* `com.app.recetario.domain.calculator.FormulationCalculator`
  * Funciones puras `normalizeName`, `calculateMetrics` y `scaleRecipe`.
* `com.app.recetario.ui.RecetarioApp`
  * Interfaz Jetpack Compose + Material 3 con `ModalNavigationDrawer`, Dashboard, Parámetros, Configuración y detector de triple toque (ventana de 1200 ms) para QA.
