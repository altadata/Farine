param(
    [string]$ProjectRoot = "C:\DESARROLLOS\ANDROID\Farine",
    [string]$SdkRoot     = (Join-Path $env:LOCALAPPDATA "Android\Sdk")
)

$ErrorActionPreference = "Stop"

Write-Host "=== Preparando entorno completo para compilar Farine ===" -ForegroundColor Cyan

# 1. Limpiar JAVA_HOME si tiene basura o marcadores inválidos (ej. <RUTA_ENCONTRADA>)
if ($env:JAVA_HOME -and ($env:JAVA_HOME -match "[<>]")) {
    Write-Host "[AVISO] JAVA_HOME contenia caracteres invalidos; se limpiara." -ForegroundColor Yellow
    $env:JAVA_HOME = $null
}

# 2. Instalar Eclipse Temurin JDK 17 si no existe
$jdkDir = Get-ChildItem "C:\Program Files\Eclipse Adoptium" -Directory -Filter "jdk-17*" -ErrorAction SilentlyContinue | Select-Object -First 1
if (-not $jdkDir) {
    Write-Host "Instalando Eclipse Temurin JDK 17 con winget..." -ForegroundColor Yellow
    winget install --id EclipseAdoptium.Temurin.17.JDK -e --accept-package-agreements --accept-source-agreements
    $jdkDir = Get-ChildItem "C:\Program Files\Eclipse Adoptium" -Directory -Filter "jdk-17*" | Select-Object -First 1
}

if (-not $jdkDir -or -not (Test-Path (Join-Path $jdkDir.FullName "bin\java.exe"))) {
    throw "No se pudo encontrar el JDK 17 instalado."
}

$javaHome = $jdkDir.FullName
[Environment]::SetEnvironmentVariable("JAVA_HOME", $javaHome, "User")
$env:JAVA_HOME = $javaHome

$userPath = [Environment]::GetEnvironmentVariable("Path", "User")
if ($userPath -notlike "*$javaHome\bin*") {
    [Environment]::SetEnvironmentVariable("Path", "$javaHome\bin;$userPath", "User")
}
if ($env:Path -notlike "*$javaHome\bin*") {
    $env:Path = "$javaHome\bin;$env:Path"
}
Write-Host "[OK] JAVA_HOME configurado: $javaHome" -ForegroundColor Green

# 3. Configurar carpeta base y variables del Android SDK
if (-not (Test-Path $SdkRoot)) {
    New-Item -ItemType Directory -Path $SdkRoot -Force | Out-Null
}
[Environment]::SetEnvironmentVariable("ANDROID_HOME", $SdkRoot, "User")
[Environment]::SetEnvironmentVariable("ANDROID_SDK_ROOT", $SdkRoot, "User")
$env:ANDROID_HOME = $SdkRoot
$env:ANDROID_SDK_ROOT = $SdkRoot
Write-Host "[OK] ANDROID_HOME configurado: $SdkRoot" -ForegroundColor Green

# 4. Instalar Android Command-Line Tools si no existe sdkmanager.bat
$cmdlineZip = Join-Path $env:TEMP "cmdline-tools.zip"
$cmdlineUrl = "https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip"
$destLatest = Join-Path $SdkRoot "cmdline-tools\latest"
$sdkManager = Join-Path $destLatest "bin\sdkmanager.bat"

if (-not (Test-Path $sdkManager)) {
    Write-Host "Descargando Android Command-Line Tools..." -ForegroundColor Cyan
    Invoke-WebRequest -Uri $cmdlineUrl -OutFile $cmdlineZip
    $tempExtract = Join-Path $env:TEMP "cmdline-extract"
    if (Test-Path $tempExtract) { Remove-Item $tempExtract -Recurse -Force }
    Expand-Archive -Path $cmdlineZip -DestinationPath $tempExtract -Force

    New-Item -ItemType Directory -Path (Join-Path $SdkRoot "cmdline-tools") -Force | Out-Null
    if (Test-Path $destLatest) { Remove-Item $destLatest -Recurse -Force }
    Move-Item -Path (Join-Path $tempExtract "cmdline-tools") -Destination $destLatest -Force
    Remove-Item $cmdlineZip, $tempExtract -Recurse -Force -ErrorAction SilentlyContinue
}
Write-Host "[OK] Command-Line Tools listos: $sdkManager" -ForegroundColor Green

# 5. Aceptar licencias e instalar paquetes exactos requeridos por Farine
Write-Host "Aceptando licencias del Android SDK..." -ForegroundColor Cyan
$prevPref = $ErrorActionPreference
$ErrorActionPreference = "Continue"

1..20 | ForEach-Object { "y" } | & $sdkManager "--sdk_root=$SdkRoot" --licenses | Out-Null

Write-Host "Instalando platform-tools, build-tools;36.0.0 y platforms;android-37.0..." -ForegroundColor Cyan
& $sdkManager "--sdk_root=$SdkRoot" "platform-tools" "build-tools;36.0.0" "platforms;android-37.0"
$sdkExitCode = $LASTEXITCODE
$ErrorActionPreference = $prevPref

if ($sdkExitCode -ne 0) {
    throw "sdkmanager fallo con codigo de salida $sdkExitCode"
}
Write-Host "[OK] Paquetes de Android SDK instalados." -ForegroundColor Green

# 6. Generar o actualizar local.properties en el proyecto
if (Test-Path $ProjectRoot) {
    $sdkEscaped = $SdkRoot.Replace("\", "\\").Replace(":", "\:")
    $localProps = Join-Path $ProjectRoot "local.properties"
    "sdk.dir=$sdkEscaped" | Set-Content -Path $localProps -Encoding ASCII
    Write-Host "[OK] local.properties actualizado en: $localProps" -ForegroundColor Green
} else {
    Write-Host "[AVISO] No se encontro $ProjectRoot. Copia el proyecto antes de compilar." -ForegroundColor Yellow
}

# 7. Verificación rápida de Java
Write-Host "`nVerificando Java..." -ForegroundColor Cyan
$prevPref = $ErrorActionPreference
$ErrorActionPreference = "Continue"
& java -version 2>&1 | ForEach-Object { Write-Host $_ }
$ErrorActionPreference = $prevPref

Write-Host "`n[OK] Entorno listo. Ya puedes ejecutar Compilar-Farine.ps1." -ForegroundColor Green