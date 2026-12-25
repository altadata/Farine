# Guía de Instalación y Despliegue — Recetario IA (v1.2)

## 1. Requisitos del entorno

* Windows 11 con PowerShell.
* Android Studio / Android SDK Platform-Tools (`adb` disponible en el `PATH`).
* Teléfono Android con **Depuración USB** activada y conectado por cable.
* `gradle.properties` configurado con `android.disallowKotlinSourceSets=false` (necesario para compatibilidad con AGP 9.5.3 + KSP 2.1.0).

## 2. Stack y versiones verificadas en `app/build.gradle.kts`

* **AGP:** `9.5.3`
* **Kotlin:** `2.1.0` + plugin `org.jetbrains.kotlin.plugin.compose` (`2.1.0`)
* **Compose BOM:** `2025.02.00` (UI, Material 3, `material-icons-extended`, `activity-compose:1.10.1`)
* **Room:** `2.7.0` + **KSP:** `2.1.0-1.0.29`
* **Kotlinx Serialization JSON:** `1.7.3`
* **Google Generative AI SDK:** `0.9.0`

## 3. Compilación, instalación y lanzamiento por USB

```powershell
Set-Location "C:\DESARROLLOS\ANDROID\Recetario"
.\gradlew.bat assembleDebug --no-configuration-cache
adb install -r ".\app\build\outputs\apk\debug\app-debug.apk"
adb shell monkey -p com.app.recetario -c android.intent.category.LAUNCHER 1
```

## 4. Verificación rápida de ejecución

```powershell
adb shell pidof com.app.recetario
```

Si devuelve un número de proceso (PID), la aplicación está ejecutándose correctamente.
