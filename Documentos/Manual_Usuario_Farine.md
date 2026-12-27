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
- **Cantidad de piezas (unidades a producir):** campo numérico entero (`pieceCount`).
- **Peso unitario (g):** campo numérico decimal (`unitWeightGrams`).

## 4. Guardado y cierre
- Guardar cambios desde el editor o salir de la pantalla aplicando el flujo de persistencia configurado.
