# Informe_QA — Farine (`com.app.farine`)

**Fecha:** 2026-12-27 23:03 (UTC-04) · **Asistente / Aplicación:** Farine · **Alcance:** consolidación QA, barrido de referencias `parametro|parameter|onopenparameters`, compilación Gradle, auditoría SQLite en dispositivo (`108862543T013969`) y documentación.

## 1. Evidencia de comandos reales

### Git y estado del repositorio
- El commit `66d16c7` (`docs(farine): actualizar reglas, avances y generar Informe_QA`) modificó únicamente `Documentos/Reglas de la aplicación.md` (13 inserciones, 1 eliminación).
- En el último `git status -s` se observan: `M Documentos/Informe_QA.md`, `?? AGENTS.MD`, `?? cache/`, `?? opencode.json`.
- Rama `main` adelantada 3 commits respecto a `origin/main` (pendiente `git push`).

### Compilación y pruebas (PowerShell / Gradle)
- `gradlew.bat testDebugUnitTest assembleDebug` → **BUILD SUCCESSFUL** (45 tareas, `UP-TO-DATE`, caché de configuración reutilizada).
- Nota de entorno: Kotlin JVM target cae a `JVM_24` por no soportar aún JDK 25; advertencia experimental de AGP sobre `android.disallowKotlinSourceSets=false`.

### Barrido de referencias (`parametro|parameter|onopenparameters`) en `app/src/`
- Persisten referencias activas en:
  - `app/src/androidTest/assets/com.app.farine.data.local.AppDatabase/2.json` (`ingredient_parameters`).
  - `app/src/main/java/com/app/farine/data/local/AppDatabase.kt`, `RecetarioDaos.kt`, `IngredientParameterEntity.kt`.
  - `app/src/main/java/com/app/farine/domain/calculator/FormulationCalculator.kt`.
  - `app/src/main/java/com/app/farine/ui/RecetarioApp.kt` (`Screen.PARAMETERS`, `ParametersScreen`, `onOpenParameters`, `parameterCount`, y mojibake en línea 375: `Ãƒâ€šÃ‚Â¿Seguro que deseas eliminar los parametros de ''?`).
  - Referencias criptográficas esperadas en `app/src/main/java/com/app/farine/data/security/ApiKeyStore.kt` (`KeyGenParameterSpec`, `GCMParameterSpec`).

### Auditoría SQLite — Historial y dispositivo (`108862543T013969`)
- **Extracción inicial sin dispositivo:** `adb.exe: no devices/emulators found`, archivos de `cache/` en 0 bytes y `0|-1|-1` en `wal_checkpoint`.
- **QA-SQLITE-01 — Corrupción UTF-16LE (error 26) [RESUELTO]:** Con el dispositivo `108862543T013969` conectado, la redirección `>` de PowerShell produjo cabecera `FFFE530051004C00...` (`file is not a database (26)`). La extracción binaria vía `cmd /c` restauró `53514C69746520666F726D6174203300` (`SQLite format 3`) y `PRAGMA wal_checkpoint(TRUNCATE)` devolvió `0|0|0`.
- **QA-SQLITE-02 — Copia extraída sin esquema de Room [BLOQUEADO / PENDIENTE DE RE-EXTRACCIÓN]:**
  - En `run-as com.app.farine ls -la databases` existen `recetario_ia.db` (4096 bytes), `recetario_ia.db-shm` (32768 bytes) y `recetario_ia.db-wal` (379072 bytes), además de `./cache/recetario_ia.db.lck`.
  - `cache\recetario_ia.db` tiene `PRAGMA user_version = 0` y solo `android_metadata` (`CREATE TABLE android_metadata (locale TEXT)`).
  - `scripts\auditar_recetario_ia.sql` falla con `no such table: recipes` por ausencia de esquema en la copia auditada.
- **Copias locales previas (referencia):**
  - `logs/db_inspect/recetario_ia.db` (`user_version = 2`, `wal_checkpoint(TRUNCATE) = (0, 0, 0)`): 1 receta, 1 ingrediente, 0 huérfanas, 0 duplicados.
  - `build/audit/recetario_ia.db` (`user_version = 2`, `wal_checkpoint(TRUNCATE) = (0, 0, 0)`): 1 receta, 4 ingredientes, 0 huérfanas, 0 duplicados.

## 2. Estado funcional y deuda técnica

### Encabezado obligatorio de receta (Farine)
- Requisito vigente: el usuario debe ingresar **cantidad de piezas** (unidades a producir) y **peso unitario** como parte del encabezado de la receta.
- Pendiente de confirmar en BD viva con esquema v3 (la extracción actual está en `user_version = 0`).

### Módulos y codificación
- **Parámetros / Ingredientes:** pendiente completar la migración de `PARAMETERS` / `IngredientParameterEntity` en `app/src/` y corregir el mojibake en `RecetarioApp.kt:375`.
- **Prefermentos** y **Utilitarios:** mantienen marcadores de posición.
- **Ayuda:** `showHelpInReportDrawer` sin diferenciación visible en el panel derecho.

## 3. Conclusiones y siguiente paso
- `testDebugUnitTest` y `assembleDebug` están en verde (`BUILD SUCCESSFUL`).
- La auditoría SQLite sobre `cache\recetario_ia.db` sigue bloqueada por `user_version = 0` (solo `android_metadata`), pese a tener cabecera válida y checkpoint `0|0|0`.
- Re-extraer tras cierre limpio/checkpoint de **Farine** o revisar si existe otra ruta de BD, y añadir guarda defensiva en `scripts\auditar_recetario_ia.sql`.

## 4. Actualización posterior (commit `2d40cd6`)
- `scripts/auditar_recetario_ia.sql` fue endurecido y ahora comienza con `PRAGMA foreign_key_check;` como control de integridad referencial (debe devolver cero filas).
- El resumen normaliza títulos con `LOWER(TRIM(COALESCE(title, '')))` y excluye títulos vacíos de `duplicate_title_groups`; se mantienen `orphan_recipes = 0` y `duplicate_title_groups = 0` como criterios de aceptación.
- La documentación del proyecto se actualizó a la identidad **Farine** (`com.app.farine`) y se documentaron la cantidad de piezas y el peso unitario; la re-extracción de la BD v3 desde el dispositivo para evidenciar las columnas nuevas y `PRAGMA foreign_key_check` sigue pendiente.
