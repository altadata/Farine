# Documentación de Usuario — Farine

## 1. Acceso y dashboards
- **1.1 Dashboard principal:** punto de entrada con accesos rápidos (Foto, Agregar, Pegar, Buscar y **Nuevo**).
- **1.2 Dashboard de recetas:** listado y gestión de recetas existentes con acción **Nuevo**.

## 2. Flujo del botón “Nuevo”
1. Si existe una receta en curso con encabezado activo y contenido no vacío, se normaliza y guarda.
2. Se limpia la plantilla de edición (`status = "Borrador"`, ingredientes/campos reseteados, `pieceCount = ""`, `unitWeightGrams = ""`).
3. Se abre/mantiene el editor y se enfoca el campo principal del encabezado.

## 3. Encabezado de receta y producción
- **Nombre, categoría y notas:** identificación general de la receta.
- **Cantidad de piezas (unidades a producir):** campo numérico entero (`pieceCount`); solo se aceptan dígitos y debe ser mayor que `0`. Si se deja vacío o inválido al guardar, Farine usa `1` por defecto. Al reabrir una receta se muestra la cantidad guardada.
- **Peso unitario (g):** campo numérico decimal (`unitWeightGrams`) en gramos; acepta punto o coma decimal y debe ser mayor que `0.0`. Si se deja vacío o inválido al guardar, Farine usa `0.0` por defecto. Al reabrir una receta se muestra el peso guardado si es mayor que `0.0`.
- Ambos datos se conservan al guardar una receta en curso antes de pulsar **Nuevo** y quedan disponibles al reabrir la receta para edición.

## 4. Guardado y cierre
- Guardar cambios desde el editor o salir de la pantalla aplicando el flujo de persistencia configurado. Un borrador en blanco no se guarda.

## 5. Menú y módulos
- El menú lateral conserva **Prefermentos**, **Utilitarios** y **Ayuda** (panel lateral derecho), además de las secciones de gestión de recetas, ingredientes, configuración y equivalencias.
- La aplicación y el asistente se llaman **Farine**.
