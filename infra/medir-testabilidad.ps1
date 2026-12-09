# T-04 / SCRUM-31 (RQ-02 Testabilidad): corre las pruebas de los dos servicios y deja la evidencia
# en docs/mediciones/: informe de cobertura (JaCoCo) y tiempo de la suite.
# Desde la raíz del repositorio, con Docker Desktop abierto:
#   powershell -ExecutionPolicy Bypass -File .\infra\medir-testabilidad.ps1
param([string]$Maven = $(if ($env:OS -eq 'Windows_NT') { '.\mvnw.cmd' } else { './mvnw' }))
$ErrorActionPreference = 'Stop'
$raiz = Split-Path $PSScriptRoot -Parent
$salida = Join-Path $raiz 'docs/mediciones'
New-Item -ItemType Directory -Force $salida | Out-Null
$utf8 = New-Object Text.UTF8Encoding $false

# 1. Suite completa de cada servicio: tiempo, resultado y cobertura de instrucciones de la capa de dominio.
$resumen = @()
foreach ($servicio in 'torneo-service', 'estadisticas-service') {
    Push-Location (Join-Path $raiz $servicio)
    $reloj = [Diagnostics.Stopwatch]::StartNew()
    $log = & $Maven -B verify 2>&1
    $reloj.Stop()
    $estado = if ($LASTEXITCODE -eq 0) { 'BUILD SUCCESS' } else { 'FALLÓ' }
    $pruebas = ($log | Select-String 'Tests run: \d+, Failures: \d+, Errors: \d+, Skipped: \d+$' | Select-Object -Last 1).Line -replace '^\[\w+\]\s*', ''
    $dominio = Import-Csv 'target/site/jacoco/jacoco.csv' | Where-Object { $_.PACKAGE -like '*.dominio' }
    $cubiertas = ($dominio | Measure-Object INSTRUCTION_COVERED -Sum).Sum
    $faltantes = ($dominio | Measure-Object INSTRUCTION_MISSED -Sum).Sum
    $porcentaje = [math]::Round(100 * $cubiertas / ($cubiertas + $faltantes), 1)
    $destino = Join-Path $salida "cobertura-$servicio"
    if (Test-Path $destino) { Remove-Item -Recurse -Force $destino }
    Copy-Item -Recurse 'target/site/jacoco' $destino
    $resumen += "$servicio | $pruebas | tiempo total $([math]::Round($reloj.Elapsed.TotalSeconds)) s | cobertura de instrucciones del dominio $porcentaje % | $estado"
    Pop-Location
}
$resumen = @("Medición RQ-02 del $(Get-Date -Format s) (meta: dominio >= 70 %, suite < 60 s)") + $resumen
[IO.File]::WriteAllLines((Join-Path $salida 'testabilidad.txt'), [string[]]$resumen, $utf8)
$resumen
