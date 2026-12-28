# Especificaciones funcionales (aplicación, paneles, opciones de menú, opciones del dashboard principal, botones y acciones de menú contextual)

**Producto / Asistente:** Farine (`com.app.farine`) · **Versión:** v2 · **Esquema de referencia:** Room v3 (`recetario_ia.db`)

## 1. Gobernanza y actualización continua
- Mantener este documento memoria ampliado y actualizado de inmediato ante cada avance, regla o cambio de esquema.
- Conservar la denominación oficial **Farine** en toda la documentación, UI y manuales.
- **Renombrado:** la aplicación y el asistente se denominan **Farine** (`com.app.farine`); las referencias históricas a "Recetario IA" o `com.app.recetario` corresponden a la etapa previa y no deben usarse en documentación nueva. El archivo Room conserva el nombre histórico `recetario_ia.db` y el alias de clave `recetario_gemini_key_alias` por compatibilidad de datos existentes.

## 2. Encabezado obligatorio de receta (Room v3)
- Toda receta exige **cantidad de piezas** (unidades a producir, defecto `1`) y **peso unitario** (defecto `0.0`), propagados en alta, edición y reapertura.
- **Cantidad de piezas (`pieceCount`):**
  - Significado: número de unidades a producir de la receta.
  - Tipo/validación: entero estrictamente mayor que `0`; en UI solo se permiten dígitos (`filter { it.isDigit() }`), sin signos ni decimales.
  - Persistencia: si el borrador está vacío o es inválido (`0`, negativo o no numérico), se guarda el valor por defecto `1`.
  - Borrador nuevo: se inicializa en `""`; al reabrir una receta con valor `> 0` se muestra su número y con `1` o menos se muestra vacío.
- **Peso unitario (`unitWeightGrams`):**
  - Significado: peso de cada unidad producida, expresado en gramos (`g`).
  - Tipo/validación: decimal flexible (`parseFlexibleDouble`) que acepta punto o coma decimal; debe ser estrictamente mayor que `0.0`.
  - Persistencia: si el borrador está vacío o es inválido, se guarda el valor por defecto `0.0`.
  - Borrador nuevo: se inicializa en `""`; al reabrir una receta con valor `> 0.0` se muestra su valor y con `0.0` o menos se muestra vacío.
- **Esquema de referencia:** `recipes.pieceCount INTEGER NOT NULL DEFAULT 1` y `recipes.unitWeightGrams REAL NOT NULL DEFAULT 0.0` (migración `2 -> 3` en `AppDatabase.kt`).
- **Trazabilidad:** `NewRecipeDraftState`/`RecipeSummaryUi` y `NewRecipeScreen.kt` editan y muestran ambos campos; `RecipePersistenceBridge.kt` los parsea y persiste en alta y edición; `RecetarioApp.kt` los rellena al reabrir; `HomeFlowIntegration.kt` los conserva al guardar la receta en curso antes de limpiar el editor.

## 3. Paneles, menú y dashboard
- Tres zonas complementarias: menú izquierdo (índice y submenús), panel central (dashboard principal) y panel derecho (panel de informes y Guía de Ayuda).
- Menú lateral: incluye **Prefermentos**, **Utilitarios** y **Ayuda** (panel lateral derecho) con `when (currentScreen)` exhaustivo y sin archivos `*.bak`.
- Flujo post-foto: validar si es receta; si no lo es, rechazar y bloquear persistencia; si es válida, mostrar nombre e ingredientes y usar el botón unificado **`Nueva receta`** (mismo comportamiento que Dashboard y editor).
- Anti-huérfanos: no persistir `DRAFT_PHOTO` vacíos; reutilizar el identificador del borrador.

## 4. Auditoría SQLite en Android 13 (WAL)
- Extraer `recetario_ia.db`, `recetario_ia.db-wal` y `recetario_ia.db-shm` vía `run-as com.app.farine` hacia `cache/` (extracción binaria para evitar corrupción UTF-16 de PowerShell), consolidar con `PRAGMA wal_checkpoint(TRUNCATE);` y auditar con `scripts/auditar_recetario_ia.sql`.
- El script vigente (endurecido en el commit `2d40cd6`) ejecuta:
  1. `PRAGMA foreign_key_check;` como control de integridad referencial (debe devolver cero filas).
  2. Resumen de integridad con `total_recipes`, `total_ingredients`, `orphan_recipes` y `duplicate_title_groups`, normalizando títulos con `LOWER(TRIM(COALESCE(title, '')))` y excluyendo títulos vacíos de los duplicados.
  3. Listado de recetas huérfanas (sin filas en `recipe_ingredients`).
  4. Listado de grupos con título duplicado bajo `LOWER(TRIM(title))`.

## 5. Estado QA de referencia (2026-12-27, consolidado)
- **Encabezado de receta:** persistido en Room v3 (`recipes.pieceCount INTEGER NOT NULL DEFAULT 1`, `recipes.unitWeightGrams REAL NOT NULL DEFAULT 0.0`, migración `2 -> 3`) y propagado en alta, edición y reapertura.
- **Compilación:** `gradlew.bat testDebugUnitTest assembleDebug` en verde (`BUILD SUCCESSFUL`) según `Documentos/Informe_QA.md`; pruebas `FarineRecipeFlowTest` cubren parseo y limpieza de ambos campos.
- **Brechas abiertas:** `Screen.PREFERMENTOS` y `Screen.UTILITARIOS` muestran placeholders en `RecetarioApp.kt` (falta conectar `PrefermentosScreen` y `UtilitariosScreen`); la bandera `showHelpInReportDrawer` se asigna al pulsar Ayuda pero no se consume en el contenido del panel derecho.
- **Auditoría de dispositivo:** la última extracción auditada quedó en `user_version = 0` (solo `android_metadata`), por lo que sigue pendiente re-extraer la BD viva v3 y verificar `PRAGMA foreign_key_check` y las columnas nuevas.
- **Evidencia:** ver `Documentos/Informe_QA.md`.

## 6. Reglas de aceptación — Farine (criterio de cierre y objetivo)
- **Identidad y arquitectura:** La aplicación se denomina **Farine** (`com.app.farine`) y organiza su interfaz en tres zonas (menú izquierdo, panel central y panel derecho de informes/ayuda).
- **Encabezado de receta:** El usuario debe ingresar **cantidad de piezas (unidades a producir)** y **peso unitario** como parte del encabezado de la receta, manteniendo la coherencia con la persistencia/migración vigente.
- **Panel lateral derecho y Ayuda:** La opción **Ayuda** debe activar y consumir `showHelpInReportDrawer` para renderizar `FarineHelpPanelContent` (sin quedar oculta tras el informe normal) y restablecer el estado al cerrar el drawer.
- **Prefermentos y Utilitarios:** Los prefermentos conservan la regla de 100% base sobre su propia harina (hasta 2 decimales), y las restauraciones en Utilitarios exigen copia previa, advertencias y confirmación explícita (`RESTAURAR`).
- **Integridad de datos (SQLite / WAL):** Antes de auditar o respaldar, se debe consolidar el WAL (`PRAGMA wal_checkpoint(TRUNCATE);`). El criterio de aceptación para `scripts/auditar_recetario_ia.sql` es:
  - `PRAGMA foreign_key_check;` sin filas (integridad referencial válida).
  - `orphan_recipes = 0` (ninguna receta en `recipes` sin filas en `recipe_ingredients`).
  - `duplicate_title_groups = 0` (ningún grupo duplicado bajo `LOWER(TRIM(title))`, ignorando títulos vacíos).
- **Nota de estado:** Criterio de cierre/objetivo; verificar su cumplimiento efectivo en código Kotlin/Compose y en la base de datos del dispositivo antes de marcarlo como completado.
