# Avances — Farine

- **2026-12-27 00:19:** Compilación debug en verde tras corregir RecetarioApp.kt y NewRecipeScreen.kt.
- Pruebas JUnit (FarineRecipeFlowTest) cubriendo borrador en blanco con loadedRecipeId.
- Sincronización de recipeDraft y key(editorResetNonce, homeFlow.draft.loadedRecipeId) para limpiar el editor desde cero.
- **2026-12-27:** Encabezado de receta en Room v3 con cantidad de piezas y peso unitario; sincronización de documentación y reglas de codificación en Git (8c9227b).
- **2026-12-27 22:15:** QA de solo lectura en OpenCode: `git status -s` sin cambios versionados (solo `AGENTS.MD` y `opencode.json` sin seguimiento); `git log -n 3 --oneline` en `b5e6368`. Sin dispositivo conectado en ADB (`adb.exe devices` vacío) y sin JVM en WSL (`java: NO`), por lo que no se ejecutaron Gradle ni auditoría del dispositivo. Copias locales auditadas (`logs/db_inspect/recetario_ia.db`, `build/audit/recetario_ia.db`): `user_version=2`, `total_recipes=1`, `total_ingredients=1`/`4`, `orphan_recipes=0`, `duplicate_title_groups=0`; las copias son anteriores a Room v3 y aún no tienen `pieceCount`/`unitWeightGrams`. Brechas vigentes: Prefermentos y Utilitarios son placeholders y `showHelpInReportDrawer` no se consume en el contenido del panel derecho. Detalle en `Documentos/Informe_QA.md`.
