# Reglas de la aplicación — Farine

**Versión:** 1.0 (Actualizada al 26 de diciembre de 2026)  
**Ámbito:** Recetario IA / Flujo de edición y persistencia de recetas (`NewRecipeScreen.kt`, `DraftValidation.kt`, `RecipePersistenceBridge.kt`).

---

## 1. Reglas vigentes de edición y encabezado de recetas

### R-18.1 — Encabezado obligatorio antes de registrar ítems en recetas nuevas
- Cuando se trate de una receta nueva (procedente de cualquier origen) o cuando se haya blanqueado el área de edición (`loadedRecipeId == null` o `id <= 0`), **solo la plantilla del encabezado está habilitada** para la carga de datos.
- Las plantillas de ingreso de ítems (**Ingredientes**, **Preparaciones** y **Elaboración**) deben estar **bloqueadas de forma real** (el usuario no puede introducir ningún dato, dictar ni agregar ítems en ellas hasta que el encabezado se haya registrado).
- **No** se debe atenuar toda el área de edición de la receta; el encabezado y el botón de **Guardar receta** del encabezado permanecen activos y legibles.

### R-18.2 — Botón «Guardar receta» duplicado (encabezado y pie)
- Se mantiene el botón **Guardar receta** en su posición inferior actual.
- Se añade un segundo botón **Guardar receta** dentro de la plantilla del encabezado.
- Ambos botones ejecutan la misma normalización, validación y persistencia (`onSaveRecipe`).

### R-18.3 — Recetas válidas solo con encabezado (sin ítems)
- Se elimina la restricción que impedía guardar recetas sin ingredientes o sin pasos.
- Una receta con encabezado válido (nombre obligatorio, no vacío, hasta 140 caracteres; categoría y observaciones opcionales) es válida aun cuando no tenga ingredientes, preparaciones ni pasos de elaboración.
- En `DraftValidation.kt`, `validateDraftForPersistence` mantiene `requireSteps: Boolean = false` y `requireAtLeastOneIngredient: Boolean = false` por defecto.
- En `RecipePersistenceBridge.kt`, se valida el draft antes de normalizar el título final, se admite `ingredientRows` vacío y se usa `parseFlexibleDouble` para cantidades.

### R-18.4 — Carga desde recetas recientes
- El usuario puede ir a la lista de recetas recientes y seleccionar una receta existente.
- Al cargarse (`loadedRecipeId > 0`), la receta pasa al flujo normal y se habilitan las secciones de **Ingredientes**, **Preparaciones** y **Elaboración**.

### R-18.5 — Comportamiento del botón «Eliminar receta»
- El botón **Eliminar receta** solo debe estar **activo** cuando exista una receta viva en el área de edición (`loadedRecipeId != null && loadedRecipeId > 0`).
- Si no hay recetas vivas en el área de edición, el botón **Eliminar receta** debe estar **deshabilitado y atenuado**.
- Al confirmar la eliminación de la receta, se debe **limpiar/blanquear el área de edición** (restableciendo el borrador sin `loadedRecipeId`), volviendo el botón a su estado atenuado y re-bloqueando las plantillas de ítems.

---

## 2. Reglas técnicas y de calidad de flujo asociadas

### R-01 — Validación numérica flexible
- Las cantidades numéricas admiten coma o punto decimal y recortan espacios en blanco (`parseFlexibleDouble`).
- Se rechazan valores vacíos/nulos donde aplique, texto no numérico y valores no finitos (`NaN`, `Infinity`, `-Infinity`).

### R-02 — Prevención de duplicados y control de errores en persistencia
- La detección de duplicados respeta el `currentId` de la receta en edición.
- Errores de restricción SQLite/Room (`SQLiteConstraintException`) y validaciones fallidas se devuelven como `Result.failure` controlado sin tumbar el proceso.

### R-03 — Higiene de scripts y entorno de compilación
- Evitar que advertencias `stderr` de `git` (como CRLF/LF) corten scripts de PowerShell con `$ErrorActionPreference = "Stop"`.
- No dejar archivos temporales (`.bak`, logs de consola) en commits o scripts de despliegue.

---

## 3. Ubicación esperada en el proyecto Farine

- **Ruta objetivo en el equipo:** `C:\DESARROLLOS\ANDROID\Farine\Documentos\Reglas de la aplicación.md`
## Denominación y encabezado de receta (Farine)
- **Aplicación / asistente:** Farine.
- **Persistencia (96122e):** RecetarioApp.kt delega onSaveRecipe y onProcessRecipe a RecipePersistenceBridge.persist(...), sincronizando loadedRecipeId en el borrador para persistir ingredientes sin duplicar recetas.
- **Campos adicionales del encabezado:**
  - **Cantidad de piezas (unidades a producir):** entero positivo (Int).
  - **Peso unitario:** numérico en gramos por pieza (Double, compatible con parseFlexibleDouble).
- **Regla 18:** encabezado siempre activo; Ingredientes, Preparaciones y Elaboración se habilitan tras registrar el encabezado.
## Encabezado de receta: piezas y peso unitario (Farine)
- **Aplicación / asistente:** Farine.
- **Campos activos en NewRecipeDraftState y NewRecipeScreen.kt:** pieceCount (cantidad de piezas / unidades a producir) y unitWeightGrams (peso unitario en gramos).
- **Parseo en RecipePersistenceBridge.kt:** parsePieceCount y parseUnitWeightGrams (pendiente mapear a columnas Room si se añade migración).
## Flujo botón Nuevo y encabezado (Farine)
- **Aplicación / asistente:** Farine.
- **Botón Nuevo:** guarda la receta en curso si aplica, limpia el borrador mediante createFreshRecipeDraft (incluyendo **cantidad de piezas / unidades a producir** y **peso unitario**) y enfoca el encabezado.
