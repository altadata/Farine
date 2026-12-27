# Documentación Técnica — Farine

Actualizado: 2026-12-27 00:19

## Estado de compilación y pruebas
- Compilación debug (:app:compileDebugKotlin / :app:assembleDebug): **OK (sin errores)**.
- Pruebas unitarias JUnit: com.app.farine.ui.FarineRecipeFlowTest.
  - Cobertura: prepareNewRecipeFromDashboard, parsePieceCount (**cantidad de piezas / unidades a producir**), parseUnitWeightGrams (**peso unitario**) y caso borde prepareNewRecipeFromDashboard_blankDraftWithId_doesNotSaveBeforeReset.

## Limpieza real del editor al crear nueva receta
- RecetarioApp.kt: import de ndroidx.compose.runtime.key, salto de línea corregido y NewRecipeScreen envuelto con key(editorResetNonce, homeFlow.draft.loadedRecipeId) sincronizado con homeFlow.draft.
- NewRecipeScreen.kt: reparación de sintaxis y ámbito de prepDraft, LaunchedEffect de reinicio para ingredientDraft, prepDraft y stepDraft, y createFreshRecipeDraft vaciando ingredients, pieceCount (**cantidad de piezas / unidades a producir**) y unitWeightGrams (**peso unitario**).
