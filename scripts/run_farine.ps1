param(
    [switch]$Clean,
    [string]$Package = "com.app.farine",
    [string]$Repo = "C:\DESARROLLOS\ANDROID\Farine"
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$gradlew = Join-Path $Repo "gradlew.bat"
if (-not (Test-Path $gradlew)) {
    throw "No se encontro gradlew.bat en $Repo"
}

$devices = @(adb devices | Select-String -Pattern "\tdevice$" | ForEach-Object { ($_ -split "\t")[0].Trim() })
if ($devices.Count -eq 0) {
    throw "No hay ningun dispositivo Android conectado y autorizado en adb."
}

Push-Location $Repo
try {
    $gradleCmd = if ($Clean) { "clean installDebug --rerun-tasks" } else { "installDebug" }
    Write-Host "[1/3] Compilando e instalando ($gradleCmd)..." -ForegroundColor Cyan

    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    cmd.exe /d /c "`"$gradlew`" $gradleCmd"
    $gradleExit = $LASTEXITCODE
    $ErrorActionPreference = $prevEap

    if ($gradleExit -ne 0) {
        throw "Fallo Gradle con codigo $gradleExit."
    }

    Write-Host "[2/3] Reiniciando $Package..." -ForegroundColor Cyan
    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    cmd.exe /d /c "adb shell am force-stop $Package" | Out-Null
    $ErrorActionPreference = $prevEap

    Write-Host "[3/3] Lanzando $Package..." -ForegroundColor Cyan
    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    $launchOut = (cmd.exe /d /c "adb shell monkey -p $Package -c android.intent.category.LAUNCHER 1" 2>&1) | Out-String
    $launchExit = $LASTEXITCODE
    $ErrorActionPreference = $prevEap

    if ($launchExit -ne 0 -or ($launchOut -match "No activities found|monkey aborted")) {
        throw "No se pudo lanzar ${Package}: $launchOut"
    }

    Write-Host "Listo: $Package instalado y lanzado en $($devices -join ', ')." -ForegroundColor Green
}
finally {
    Pop-Location
}