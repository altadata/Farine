# Guía de Instalación y Despliegue — Farine

## 1. Requisitos del entorno

* Windows 11 con PowerShell.
* Android Studio / Android SDK Platform-Tools (`adb` disponible en el `PATH`).
* Teléfono Android con **Depuración USB** activada y conectado por cable.
* `gradle.properties` configurado con `android.disallowKotlinSourceSets=false` (necesario para compatibilidad con AGP 9.5.3 + KSP 2.1.0).

## 2. Stack y versiones verificadas en `app/build.gradle.kts`

* **AGP:** `9.5.3`
* **Kotlin:** `2.1.0` + plugin `org.jetbrains.kotlin.plugin.compose` (`2.1.0`)
* **Compose BOM:** `2025.02.00` (UI, Material 3, `material-icons-extended`, `activity-compose:1.10.1`)
* **Room:** `2.7.0` + **KSP:** `2.1.0-1.0.29` (esquema actual v3 con migración `2 -> 3`)
* **Kotlinx Serialization JSON:** `1.7.3`
* **Google Generative AI SDK:** `0.9.0`

## 3. Compilación, instalación y lanzamiento por USB

```powershell
Set-Location "C:\DESARROLLOS\ANDROID\Farine"
.\gradlew.bat assembleDebug --no-configuration-cache
adb install -r ".\app\build\outputs\apk\debug\app-debug.apk"
adb shell monkey -p com.app.farine -c android.intent.category.LAUNCHER 1
```

También puede verificarse con `.\gradlew.bat testDebugUnitTest installDebug`.

## 4. Verificación rápida de ejecución

```powershell
adb shell pidof com.app.farine
adb shell dumpsys package com.app.farine
```

Si `pidof` devuelve un número de proceso (PID), la aplicación está ejecutándose. La app y el asistente se denominan **Farine** (`com.app.farine`); el archivo Room conserva el nombre histórico `recetario_ia.db`.

## 5. Auditoría SQLite (Android 13, WAL)

Extraer `recetario_ia.db`, `recetario_ia.db-wal` y `recetario_ia.db-shm` vía `run-as com.app.farine` hacia `cache/` (copia binaria), consolidar con `PRAGMA wal_checkpoint(TRUNCATE);` y auditar con `scripts/auditar_recetario_ia.sql`, que incluye `PRAGMA foreign_key_check;`.
