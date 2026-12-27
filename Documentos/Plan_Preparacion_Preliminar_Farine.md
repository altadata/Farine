# Plan de Implementación — Parte A: Preparación Preliminar (Farine)

1. **Entorno y repositorio:** verificar `C:\DESARROLLOS\ANDROID\Farine`, rama `main` limpia y JDK/Gradle Wrapper disponibles.
2. **Auditoría de contratos:** localizar `NewRecipeDraftState`, `NewRecipeScreen.kt`, `RecipePersistenceBridge.kt`, `HomeFlowIntegration.kt` y `RecetarioApp.kt`.
3. **Diseño de esquema (opcional):** definir si `pieceCount` y `unitWeightGrams` permanecerán en borrador/parseo o se añadirán a `RecipeEntity` con su `Migration`.
4. **Criterio de salida:** alcance de archivos y pruebas unitarias acordados antes de editar código.
