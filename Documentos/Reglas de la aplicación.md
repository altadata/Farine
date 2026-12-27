# Reglas de la aplicación — Farine

Actualizado: 2026-12-27 00:19

- **Denominación:** **Farine**.
- **Encabezado de receta:** **cantidad de piezas / unidades a producir** (pieceCount) y **peso unitario** (unitWeightGrams) se limpian al iniciar una receta nueva.
- **Reinicio de editor:** pulsar **Nuevo** fuerza un borrador limpio y reinicia estados locales (ingredientDraft, prepDraft, stepDraft) mediante editorResetNonce y key(...).
- **Pruebas unitarias:** FarineRecipeFlowTest valida prepareNewRecipeFromDashboard, parsePieceCount, parseUnitWeightGrams y el caso de borrador en blanco con ID.
