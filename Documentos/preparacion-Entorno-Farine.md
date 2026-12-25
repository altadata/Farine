# Preparación del Entorno de Desarrollo y Pruebas — Farine

## 1. Propósito del documento

Este documento resume la preparación automatizada del entorno de Windows para compilar, probar y desplegar la aplicación Android **Farine**, a partir del script de aprovisionamiento proporcionado.

## 2. Parámetros de entrada y rutas por defecto

* **Raíz del proyecto (`$ProjectRoot`):** `C:\DESARROLLOS\ANDROID\Farine`
* **Raíz del Android SDK (`$SdkRoot`):** `%LOCALAPPDATA%\Android\Sdk`
* **Política de errores:** `$ErrorActionPreference = "Stop"` (detiene la ejecución ante fallos críticos).

## 3. Componentes y pasos automatizados

1. **Saneamiento de `JAVA_HOME`:**
   * Detecta y limpia marcadores inválidos o caracteres `<` / `>` en `JAVA_HOME` antes de configurar el JDK.
2. **JDK 17 (Eclipse Temurin):**
   * Busca `jdk-17*` en `C:\Program Files\Eclipse Adoptium`.
   * Si no existe, lo instala mediante `winget` (`EclipseAdoptium.Temurin.17.JDK`).
   * Valida la presencia de `bin\java.exe`, establece `JAVA_HOME` a nivel de usuario y en la sesión actual, y agrega `%JAVA_HOME%\bin` al `PATH` de usuario y de sesión si falta.
3. **Variables del Android SDK:**
   * Crea `$SdkRoot` si no existe.
   * Configura `ANDROID_HOME` y `ANDROID_SDK_ROOT` tanto en variables de usuario como en el entorno activo.
4. **Android Command-Line Tools:**
   * Descarga `commandlinetools-win-11076708_latest.zip` desde los repositorios oficiales de Google si no está presente `sdkmanager.bat`.
   * Extrae y ubica el contenido en `<SdkRoot>\cmdline-tools\latest`, limpiando archivos temporales.
5. **Licencias y paquetes SDK requeridos por Farine:**
   * Acepta licencias de forma no interactiva mediante `sdkmanager --licenses`.
   * Instala los paquetes exactos:
     * `platform-tools`
     * `build-tools;36.0.0`
     * `platforms;android-37.0`
   * Verifica el código de salida (`$LASTEXITCODE`) y aborta si es distinto de `0`.
6. **Configuración local del proyecto (`local.properties`):**
   * Si existe `$ProjectRoot`, escribe `sdk.dir=<ruta_escapada>` en codificación ASCII dentro de `local.properties`.
   * Si no existe, emite una advertencia indicando copiar el proyecto antes de compilar.
7. **Verificación final:**
   * Ejecuta `java -version` para confirmar el entorno Java activo.

## 4. Flujo recomendado de uso y pruebas

1. Ejecutar el script de preparación en PowerShell (preferiblemente con permisos suficientes para cambios de `winget` y variables de usuario).
2. Confirmar que `local.properties` apunta al SDK esperado y que `java -version` reporta JDK 17.
3. Proceder con la compilación y pruebas de Farine (por ejemplo, ejecutando `Compilar-Farine.ps1` y conectando un dispositivo o emulador con depuración USB habilitada).

## 5. Consideraciones operativas y riesgos

* **Conectividad y descarga:** Requiere acceso a internet para `winget` y para descargar `commandlinetools` y los paquetes del SDK.
* **Reinicio de terminal:** Aunque el script actualiza `$env:JAVA_HOME`, `$env:ANDROID_HOME` y `$env:Path` en la sesión actual, conviene abrir una nueva consola para verificar que otras herramientas hereden las variables de usuario.
* **Idempotencia parcial:** Reutiliza instalaciones existentes de JDK 17 y `sdkmanager.bat`, pero sobrescribe `local.properties` y revalida paquetes del SDK.
