# Especificaciones funcionales (aplicación, paneles, opciones de menú, opciones del dashboard principal, botones y acciones de menú contextual)

**Producto / Asistente:** Farine (`com.app.farine`) · **Versión:** v2 · **Esquema de referencia:** Room v3 (`recetario_ia.db`)

## 1. Gobernanza y actualización continua
- Mantener este documento memoria ampliado y actualizado de inmediato ante cada avance, regla o cambio de esquema.

## 2. Encabezado obligatorio de receta (Room v3)
- Toda receta exige **cantidad de piezas** (unidades a producir, defecto `1`) y **peso unitario** (defecto `0.0`), propagados en alta, edición y reapertura.

## 3. Paneles, menú y dashboard
- Tres zonas: menú izquierdo (índice y submenús), panel central (dashboard principal) y panel derecho (informes y Guía de Ayuda).
- Flujo post-foto: validar si es receta; si no lo es, rechazar y bloquear persistencia; si es válida, mostrar nombre e ingredientes y usar el botón unificado **`Nueva receta`** (mismo comportamiento que Dashboard y editor).
- Anti-huérfanos: no persistir `DRAFT_PHOTO` vacíos; reutilizar el identificador del borrador.

## 4. Auditoría SQLite en Android 13 (WAL)
- Extraer `recetario_ia.db`, `recetario_ia.db-wal` y `recetario_ia.db-shm` vía `run-as com.app.farine` hacia `cache/`, consolidar con `PRAGMA wal_checkpoint(TRUNCATE);` y auditar con `scripts/auditar_recetario_ia.sql`.

## 5. Estado QA de referencia (2026-12-27 22:15, solo lectura)
- **Encabezado de receta:** persistido en Room v3 (`recipes.pieceCount INTEGER NOT NULL DEFAULT 1`, `recipes.unitWeightGrams REAL NOT NULL DEFAULT 0.0`, migración `2 -> 3`) y propagado en alta, edición y reapertura.
- **Brechas abiertas:** `Screen.PREFERMENTOS` y `Screen.UTILITARIOS` muestran placeholders en `RecetarioApp.kt` (falta conectar `PrefermentosScreen` y `UtilitariosScreen`); la bandera `showHelpInReportDrawer` se asigna al pulsar Ayuda pero no se consume en el contenido del panel derecho.
- **Evidencia:** ver `Documentos/Informe_QA.md`; el dispositivo `Infinix X6837 - 13` no estuvo conectado en esta pasada y WSL no dispuso de JVM para Gradle.
