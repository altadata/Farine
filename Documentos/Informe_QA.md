# Informe_QA — Farine (`com.app.farine`)

**Fecha:** 2026-12-27 22:15 (UTC-04) · **Agente:** OpenCode (Plataforma B) · **Alcance:** solo lectura y documentación; sin editar `app/src/**`, sin `git commit` ni `git push`.

## 1. Evidencia de comandos reales

### Git
```
$ git status -s
?? AGENTS.MD
?? opencode.json

$ git log -n 3 --oneline
b5e6368 feat(ui): agregar Prefermentos, Utilitarios y Ayuda al menu de Farine
8dd4241 docs(farine): restore UTF-8 accents in Avances.md
8c9227b docs(farine): mark docx as binary and fix Avances.md encoding
```

### Herramientas disponibles en el entorno
- `adb` en WSL: NO; se usó `adb.exe` de Windows (`/mnt/c/Users/Usuario/AppData/Local/Android/Sdk/platform-tools/adb.exe`).
- `sqlite3` CLI: NO; se usó el módulo `sqlite3` de `python3`.
- `gradlew`: presente en el repo, pero `java: NO` en WSL (`java: command not found`), por lo que **no se ejecutaron** `testDebugUnitTest` ni `installDebug`.
- `adb.exe devices`: `List of devices attached` vacío → **sin dispositivo/emulador conectado**. `dumpsys package com.app.farine` y `pidof com.app.farine` devolvieron `no devices/emulators found`; no fue posible verificar la instalación ni la app en el Infinix X6837 - 13.

### Auditoría SQLite sobre copias locales (no dispositivo)
Se copiaron `logs/db_inspect/recetario_ia.db` (+ `-wal`/`-shm`) y `build/audit/recetario_ia.db` a `/tmp/opencode/farine_audit`, se consolidó WAL y se ejecutaron las consultas equivalentes a `scripts/auditar_recetario_ia.sql`:

| Copia | user_version | wal_checkpoint(TRUNCATE) | total_recipes | total_ingredients | orphan_recipes | duplicate_title_groups | Columnas pieceCount / unitWeightGrams |
|---|---|---|---|---|---|---|---|
| `logs/db_inspect/recetario_ia.db` | 2 | `(0, 0, 0)` | 1 | 1 | 0 | 0 | NO presentes |
| `build/audit/recetario_ia.db` | 2 | `(0, 0, 0)` | 1 | 4 | 0 | 0 | NO presentes |

- No se detectaron recetas huérfanas ni títulos duplicados en las copias locales.
- **Limitación real:** ambas copias locales están en esquema v2 (anteriores a Room v3), por lo que no permiten verificar la persistencia real de `pieceCount`/`unitWeightGrams` en datos existentes. La BD viva del dispositivo no pudo extraerse al no haber dispositivo conectado.

## 2. Estado funcional verificado en código (solo lectura)

### Encabezado: cantidad de piezas y peso unitario (Room v3)
- `RecipeEntity.kt`: `pieceCount: Int = 1` y `unitWeightGrams: Double = 0.0`.
- `AppDatabase.kt`: `version = 3`, `MIGRATION_2_3` agrega `pieceCount INTEGER NOT NULL DEFAULT 1` y `unitWeightGrams REAL NOT NULL DEFAULT 0.0` a `recipes`.
- `NewRecipeScreen.kt`: campos de UI "Cantidad de piezas (unidades a producir)" y "Peso unitario (g)".
- `RecipePersistenceBridge.kt`: parsea y persiste ambos campos en alta y edición (fallback `1` y `0.0`).
- `RecetarioApp.kt`: reabre la receta rellenando `pieceCount` y `unitWeightGrams`.
- `FarineRecipeFlowTest.kt`: cubre borradores con `pieceCount` y `unitWeightGrams`.
- **Estado:** implementado en código; pendiente verificación en dispositivo con BD v3 real (bloqueada por ausencia de dispositivo/JVM en esta pasada).

### Prefermentos
- Entrada presente en el menú lateral (`RecetarioApp.kt`, etiqueta "Prefermentos") y título en `TopAppBar`.
- **Brecha real:** el contenido es un placeholder: `"Prefermentos (Poolish, Biga, Biga sólida) — conectar PrefermentosScreen"`. No existe `PrefermentosScreen` conectada.

### Utilitarios
- Entrada presente en el menú lateral (`RecetarioApp.kt`, etiqueta "Utilitarios") y título en `TopAppBar`.
- **Brecha real:** el contenido es un placeholder: `"Utilitarios (Respaldar / Restaurar) — conectar UtilitariosScreen"`. No existe `UtilitariosScreen` conectada.

### Ayuda
- Entrada presente en el menú lateral (`RecetarioApp.kt`, etiqueta "Ayuda") que activa `showHelpInReportDrawer = true` y `showReportDrawer = true`; `Screen.HELP` redirige a HOME abriendo el panel lateral derecho.
- **Brecha real:** `showHelpInReportDrawer` solo se usa en `selected` del ítem de menú; no se consume en el contenido del panel derecho para distinguir el modo Ayuda/Guía.

## 3. Conclusiones
- El encabezado obligatorio (cantidad de piezas y peso unitario) está implementado y documentado en Room v3 con migración 2→3.
- Quedan dos placeholders funcionales (Prefermentos, Utilitarios) y un flag de Ayuda sin efecto en el contenido del panel derecho.
- La verificación en el dispositivo Infinix X6837 - 13 y la ejecución de Gradle quedaron pendientes por falta de dispositivo ADB conectado y de JVM en WSL; no se registran salidas inventadas.
