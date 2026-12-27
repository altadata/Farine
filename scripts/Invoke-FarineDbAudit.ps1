# Auto-generado desde sesión de PowerShell para Farine
function Invoke-FarineDbAudit {

    [CmdletBinding()]
    param(
        [string]$ProjectRoot = "C:\DESARROLLOS\ANDROID\Farine",
        [string]$PackageName = "com.app.farine",
        [string]$DbName = "recetario_ia.db",
        [string]$AuditSql = "scripts\auditar_recetario_ia.sql",
        [switch]$IncludeDetail,
        [switch]$KeepTempWal
    )

    $outDir   = Join-Path $ProjectRoot "build\audit"
    $localDb  = Join-Path $outDir $DbName
    $sqlPath  = Join-Path $ProjectRoot $AuditSql
    $remoteDb = "/data/data/$PackageName/databases/$DbName"

    New-Item -ItemType Directory -Path $outDir -Force | Out-Null

    # 1. Verificar dispositivo ADB
    $devices = adb devices 2>$null | Select-String "\tdevice$"
    if (-not $devices) {
        throw "No hay ningún dispositivo o emulador ADB conectado en estado 'device'."
    }

    # 2. Extracción binaria limpia vía cmd /c (evita corrupción de bytes en PowerShell)
    $tmpDb = "$localDb.tmp"
    if (Test-Path -LiteralPath $tmpDb) { Remove-Item -LiteralPath $tmpDb -Force }

    cmd /c "adb exec-out `"run-as $PackageName cat $remoteDb`" > `"$tmpDb`""
    if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $tmpDb) -or (Get-Item -LiteralPath $tmpDb).Length -lt 16) {
        # Respaldo dentro del sandbox de la app si cat directo falla
        adb shell "run-as $PackageName sh -c 'cp databases/$DbName cache/$DbName && chmod 644 cache/$DbName'" 2>$null
        cmd /c "adb exec-out `"run-as $PackageName cat cache/$DbName`" > `"$tmpDb`""
        adb shell "run-as $PackageName rm -f cache/$DbName" 2>$null
    }

    if (-not (Test-Path -LiteralPath $tmpDb) -or (Get-Item -LiteralPath $tmpDb).Length -lt 16) {
        throw "No se pudo extraer $DbName desde $PackageName (verifica build debuggable y ruta)."
    }

    # 3. Validar cabecera SQLite antes de reemplazar la copia local
    $headerBytes = New-Object byte[] 16
    $fs = [System.IO.File]::OpenRead($tmpDb)
    try { [void]$fs.Read($headerBytes, 0, 16) } finally { $fs.Dispose() }
    $header = [System.Text.Encoding]::ASCII.GetString($headerBytes)

    if ($header -notlike "SQLite format 3*") {
        throw "La salida extraída no es una base SQLite válida (cabecera: '$header')."
    }

    Move-Item -LiteralPath $tmpDb -Destination $localDb -Force
    Write-Host "Extraído: $localDb ($( (Get-Item -LiteralPath $localDb).Length ) bytes)" -ForegroundColor Green

    # 4. WAL opcional (por si hubo escrituras recientes sin checkpoint)
    foreach ($suffix in @("-wal", "-shm")) {
        $walTmp = "$localDb$suffix.tmp"
        cmd /c "adb exec-out `"run-as $PackageName cat $remoteDb$suffix`" > `"$walTmp`" 2>nul"
        if ((Test-Path -LiteralPath $walTmp) -and (Get-Item -LiteralPath $walTmp).Length -gt 0 -and $KeepTempWal) {
            Move-Item -LiteralPath $walTmp -Destination "$localDb$suffix" -Force
        } elseif (Test-Path -LiteralPath $walTmp) {
            Remove-Item -LiteralPath $walTmp -Force
        }
    }

    # 5. Ejecutar auditoría SQLite normalizando CRLF -> LF
    $sqliteCmd = Get-Command sqlite3.exe -ErrorAction SilentlyContinue
    if (-not $sqliteCmd) {
        Write-Warning "sqlite3.exe no está en PATH. Base guardada en: $localDb"
        return $localDb
    }

    if (Test-Path -LiteralPath $sqlPath) {
        $sqlText = (Get-Content -LiteralPath $sqlPath -Raw) -replace "`r`n", "`n"
        $sqlText | & $sqliteCmd.Source $localDb
    } else {
        Write-Warning "No se encontró $sqlPath; ejecutando auditoría base."
        $fallbackSql = @"
PRAGMA foreign_keys = ON;
.headers on
.mode column
SELECT
  (SELECT COUNT(*) FROM recipes) AS total_recipes,
  (SELECT COUNT(*) FROM recipe_ingredients) AS total_ingredients,
  (SELECT COUNT(*) FROM recipes r LEFT JOIN recipe_ingredients ri ON ri.recipeId = r.id WHERE ri.id IS NULL) AS orphan_recipes,
  (SELECT COUNT(*) FROM (SELECT LOWER(TRIM(title)) AS norm_title FROM recipes GROUP BY LOWER(TRIM(title)) HAVING COUNT(*) > 1)) AS duplicate_title_groups;
"@ -replace "`r`n", "`n"
        $fallbackSql | & $sqliteCmd.Source $localDb
    }

    if ($IncludeDetail) {
        Write-Host "`n=== Detalle de recetas e ingredientes ===" -ForegroundColor Cyan
        $detailSql = @"
.headers on
.mode column
SELECT id, title, sourceType FROM recipes ORDER BY id;
SELECT id, recipeId, name FROM recipe_ingredients ORDER BY id;
"@ -replace "`r`n", "`n"
        $detailSql | & $sqliteCmd.Source $localDb
    }

    return $localDb

}