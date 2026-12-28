# AGENTS.md — Contrato de separación para Farine (com.app.farine)

## Identidad del proyecto
- Nombre oficial de la aplicación y asistente: **Farine** (`com.app.farine`).
- Menú lateral (`RecetarioApp.kt`): mantener **Prefermentos**, **Utilitarios** y **Ayuda** (panel lateral derecho) con `when (currentScreen)` exhaustivo y sin `*.bak`.
- Encabezado de receta (`NewRecipeScreen.kt` y Room): exigir y persistir **cantidad de piezas** (unidades a producir) y **peso unitario**.

## Separación de plataformas (NO negociable)
- **Plataforma A — Esta sesión de Chrome (arquitectura y código):** decide cambios en `app/src/**`, migraciones de Room y parches de UI.
- **Plataforma B — OpenCode (este agente):** **NO** debe editar `app/src/**`, `build.gradle*`, `settings.gradle*`, `opencode.json` ni `scripts/auditar_recetario_ia.sql`. Solo puede escribir en `Documentos/Avances.md`, `Documentos/Reglas de la aplicación.md` y `Documentos/Informe_QA.md`.

## Tareas permitidas en OpenCode
1. **Pruebas y verificación:** ejecutar `.\gradlew.bat testDebugUnitTest installDebug`, comprobar `adb shell dumpsys package com.app.farine` y `adb shell pidof com.app.farine` en **Infinix X6837 - 13**.
2. **Auditoría SQLite:** consolidar WAL (`PRAGMA wal_checkpoint(TRUNCATE);`) antes de consultar `recipes` y `recipe_ingredients` según `scripts/auditar_recetario_ia.sql` (`orphan_recipes = 0`, `duplicate_title_groups = 0`).
3. **Documentación e informe:** actualizar `Documentos/Avances.md` y `Documentos/Reglas de la aplicación.md` y generar `Documentos/Informe_QA.md` con evidencia real de comandos y estado de persistencia de piezas/peso unitario.

## Prohibiciones de Git
- No ejecutar `git commit` ni `git push` sin instrucción explícita del usuario.