# Documentación Técnica — Farine

## Componentes modificados y estado actual
- **`NewRecipeDraftState` / `NewRecipeScreen.kt`:**
  - Añadidos `pieceCount` y `unitWeightGrams` con valores por defecto.
  - Añadido `createFreshRecipeDraft(source: String)`.
  - Vinculado `headerNameFocusRequester` con `Modifier.focusRequester(...)` y corregido el import `androidx.compose.ui.focus.focusRequester`.
- **`RecipePersistenceBridge.kt`:**
  - Añadidos `parsePieceCount` y `parseUnitWeightGrams` apoyados en `parseFlexibleDouble`.
- **`HomeFlowIntegration.kt`:**
  - Añadido `prepareNewRecipeFromDashboard` y helper `capitalizeHeaderField` (resolviendo visibilidad privada de `capitalizeFirstWord`).
- **`RecetarioApp.kt`:**
  - Eliminada la referencia inexistente `homeFlow.startNewRecipe()` delegando el reseteo al flujo unificado.

## Persistencia Room (pendiente de migración)
`RecipeEntity` y `RecipeDao` no se alteraron en los commits `471e98a` y `ead383c` para evitar fallos de validación de esquema. Cualquier persistencia en tabla de `pieceCount` y `unitWeightGrams` requiere columna + `Migration` explícita.

## Verificación
- `:app:compileDebugKotlin` -> OK
- `:app:testDebugUnitTest` -> OK
- `:app:assembleDebug` -> OK
- Repositorio: `https://github.com/altadata/Farine.git` (rama `main`, commits `471e98a` y `ead383c`).
## Pruebas unitarias JUnit (Farine)
- Archivo: pp/src/test/java/com/app/farine/ui/FarineRecipeFlowTest.kt.
- Cobertura: prepareNewRecipeFromDashboard, parsePieceCount (**cantidad de piezas / unidades a producir**) y parseUnitWeightGrams (**peso unitario**).
- Caso borde cubierto: borrador en blanco con loadedRecipeId no se guarda antes de limpiar (pieceCount y unitWeightGrams en vacío) en **Farine**.
## Fix de limpieza real en editor (Farine)
- ecipeDraft en RecetarioApp.kt sincronizado con editorResetNonce y homeFlow.draft para limpiar el área de edición al pulsar **Nuevo**.
- createFreshRecipeDraft vacía ingredients, pieceCount (**cantidad de piezas / unidades a producir**) y unitWeightGrams (**peso unitario**).
