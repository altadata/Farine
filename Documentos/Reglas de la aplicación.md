# Reglas de la aplicación — Farine

Actualizado: 2026-12-27 00:19

- **Denominación:** **Farine**.
- **Encabezado de receta:** **cantidad de piezas / unidades a producir** (pieceCount) y **peso unitario** (unitWeightGrams) se limpian al iniciar una receta nueva.
- **Reinicio de editor:** pulsar **Nuevo** fuerza un borrador limpio y reinicia estados locales (ingredientDraft, prepDraft, stepDraft) mediante editorResetNonce y key(...).
- **Pruebas unitarias:** FarineRecipeFlowTest valida prepareNewRecipeFromDashboard, parsePieceCount, parseUnitWeightGrams y el caso de borrador en blanco con ID.

### Regla — Importación por Foto (`DRAFT_PHOTO`)

- Al capturar o seleccionar una imagen desde la opción **Foto** del dashboard principal, NO se debe crear ni persistir ningún borrador (`DRAFT_PHOTO`) en `recipes` antes de validar el resultado de extracción.
- Si la imagen no contiene una receta con datos extraíbles mínimos utilizables —como el nombre de la receta (`title` válido, distinto de placeholders tipo `"Borrador foto"`) y una lista de ingredientes no vacía— se debe descartar en memoria, informar al usuario y no generar registros huérfanos (`ing_count = 0`).
- La persistencia en Room (`recipes` y `recipe_ingredients`) solo ocurre tras pasar la validación y en una única transacción (`@Transaction`).
