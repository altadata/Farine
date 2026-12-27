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
4. **Puente de persistencia (`RecipePersistenceBridge.kt`):**
   - `parsePieceCount(raw: String): Int?` (entero > 0) y `parseUnitWeightGrams(raw: String): Double?` (decimal flexible > 0.0).
   - Sin mutaciones destructivas de esquema Room hasta definir columnas y migración explícita.
5. **Orquestación de dashboards (`HomeFlowIntegration.kt` y `RecetarioApp.kt`):**
   - `prepareNewRecipeFromDashboard(...)` para normalizar y persistir la receta en curso (si hay encabezado activo y borrador no vacío) antes de limpiar.
   - Enfoque en encabezado al activar **Nuevo** desde dashboard principal, dashboard de recetas o editor.
