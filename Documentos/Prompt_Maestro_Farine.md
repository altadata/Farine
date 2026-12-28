# Prompt Maestro — Farine (Android / Kotlin / Jetpack Compose)

## Propósito
Especificación general para reconstruir **Farine** desde cero manteniendo la arquitectura, el flujo operativo, las reglas de validación y la compatibilidad de persistencia verificadas hasta la fecha.

## Documentos relacionados (fuente de verdad)
- `Documentos/Documentacion_Tecnica_Farine.md`
- `Documentos/Manual_Usuario_Farine.md`
- `Documentos/Reglas de la aplicación.md`
- `Documentos/Plan_Preparacion_Preliminar_Farine.md`
- `Documentos/Plan_Implementacion_e_Instalacion_Farine.md`

## Alcance funcional obligatorio
1. **Identidad y paquete:** aplicación **Farine**, paquete `com.app.farine`, actividad principal `com.app.farine/.MainActivity`.
2. **Estado de borrador (`NewRecipeDraftState`):**
   - Campos base (`source`, `status`, `recipeName`, `category`, `notes`, `ingredients`, `loadedRecipeId`, etc.).
   - Campos de producción en encabezado: `pieceCount: String = ""` (cantidad de piezas / unidades a producir) y `unitWeightGrams: String = ""` (peso unitario en gramos).
3. **Pantalla de creación/edición (`NewRecipeScreen.kt`):**
   - Campos numéricos/decimales para `pieceCount` (solo dígitos) y `unitWeightGrams`.
   - `createFreshRecipeDraft(source)` para reiniciar el borrador en estado `"Borrador"` con `pieceCount = ""` y `unitWeightGrams = ""`.
   - `FocusRequester` (`headerNameFocusRequester`) importado con `androidx.compose.ui.focus.focusRequester` y asignado al campo principal del encabezado.
4. **Puente de persistencia (`RecipePersistenceBridge.kt`) y Room v3:**
   - `parsePieceCount(raw: String): Int?` (entero > 0) y `parseUnitWeightGrams(raw: String): Double?` (decimal flexible > 0.0); en persistencia, valores vacíos o inválidos caen a `1` y `0.0`.
   - `RecipeEntity` (`recipes`) incluye `pieceCount: Int = 1` y `unitWeightGrams: Double = 0.0`; `MIGRATION_2_3` agrega `pieceCount INTEGER NOT NULL DEFAULT 1` y `unitWeightGrams REAL NOT NULL DEFAULT 0.0`.
   - Persistencia en alta y edición; reapertura en `RecetarioApp.kt`; conservación en `HomeFlowIntegration.kt` antes de limpiar el editor.
5. **Orquestación de dashboards (`HomeFlowIntegration.kt` y `RecetarioApp.kt`):**
   - `prepareNewRecipeFromDashboard(...)` para normalizar y persistir la receta en curso (si hay encabezado activo y borrador no vacío) antes de limpiar.
   - Enfoque en encabezado al activar **Nuevo** desde dashboard principal, dashboard de recetas o editor.
6. **Identidad y auditoría:**
   - La aplicación es **Farine** (`com.app.farine`); se conservan `recetario_ia.db` y `recetario_gemini_key_alias` por compatibilidad histórica.
   - Flujo SQLite: extracción binaria vía `run-as com.app.farine`, `PRAGMA wal_checkpoint(TRUNCATE);` y `scripts/auditar_recetario_ia.sql` (inicia con `PRAGMA foreign_key_check;`; `orphan_recipes = 0`, `duplicate_title_groups = 0`).
