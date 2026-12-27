# Reglas y Políticas — Farine

## Identidad
- La aplicación y su flujo operativo se denominan **Farine** (`com.app.farine`).

## Políticas de datos y encabezado
- `pieceCount` acepta únicamente dígitos y se parsea como entero positivo (`> 0`).
- `unitWeightGrams` se parsea con `parseFlexibleDouble` como valor positivo (`> 0.0`).
- Los campos nuevos no deben romper llamadas existentes ni forzar migraciones implícitas en Room.

## Políticas de navegación y guardado
- Al pulsar **Nuevo** desde cualquier dashboard o desde el editor, se prioriza no perder la receta en curso: guardar si aplica -> limpiar borrador -> enfocar encabezado.

## Políticas de scripts y codificación
- Escribir archivos Kotlin/Markdown en UTF-8 sin BOM.
- Evitar pasar carpetas directamente a `Select-String -Path`; usar `Get-ChildItem -Recurse`.
## Integración prepareNewRecipeFromDashboard en Farine
- **Aplicación:** Farine (com.app.farine).
- **Botón Nuevo:** conectado a prepareNewRecipeFromDashboard en RecetarioApp.kt para guardar la receta en curso si aplica, limpiar el borrador (incluyendo **cantidad de piezas / unidades a producir** y **peso unitario**) y enfocar el encabezado.
- **Pruebas unitarias:** FarineRecipeFlowTest valida prepareNewRecipeFromDashboard, parsePieceCount y parseUnitWeightGrams en **Farine**.
