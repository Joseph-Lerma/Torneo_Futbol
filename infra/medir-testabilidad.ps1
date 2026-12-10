# T-04 / SCRUM-31 y SCRUM-32 (RQ-02 Testabilidad): corre las pruebas de los dos servicios y deja la evidencia
# en docs/mediciones/: informe de cobertura (JaCoCo), tiempo de la suite y la prueba del criterio invertido.
# Desde la raíz del repositorio, con Docker Desktop abierto:
#   powershell -ExecutionPolicy Bypass -File .\infra\medir-testabilidad.ps1
param([string]$Maven = $(if ($env:OS -eq 'Windows_NT') { '.\mvnw.cmd' } else { './mvnw' }))
$ErrorActionPreference = 'Stop'
$raiz = Split-Path $PSScriptRoot -Parent
$salida = Join-Path $raiz 'docs/mediciones'
New-Item -ItemType Directory -Force $salida | Out-Null
$utf8 = New-Object Text.UTF8Encoding $false

# 1. Suite completa de cada servicio: tiempo, resultado y cobertura de instrucciones de la capa de dominio.
#    El tiempo de la suite es la suma de lo que tardan las clases de prueba según los informes de Surefire;
#    el del verify completo incluye además compilar, empaquetar y generar el informe.
$resumen = @()
foreach ($servicio in 'torneo-service', 'estadisticas-service') {
    Push-Location (Join-Path $raiz $servicio)
    $reloj = [Diagnostics.Stopwatch]::StartNew()
    $log = & $Maven -B verify 2>&1
    $reloj.Stop()
    $estado = if ($LASTEXITCODE -eq 0) { 'BUILD SUCCESS' } else { 'FALLÓ' }
    $suite = (Get-ChildItem 'target/surefire-reports/TEST-*.xml' |
        ForEach-Object { [double]([xml](Get-Content $_.FullName -Raw)).testsuite.time } |
        Measure-Object -Sum).Sum
    $pruebas = ($log | Select-String 'Tests run: \d+, Failures: \d+, Errors: \d+, Skipped: \d+$' | Select-Object -Last 1).Line -replace '^\[\w+\]\s*', ''
    $dominio = Import-Csv 'target/site/jacoco/jacoco.csv' | Where-Object { $_.PACKAGE -like '*.dominio' }
    $cubiertas = ($dominio | Measure-Object INSTRUCTION_COVERED -Sum).Sum
    $faltantes = ($dominio | Measure-Object INSTRUCTION_MISSED -Sum).Sum
    $porcentaje = [math]::Round(100 * $cubiertas / ($cubiertas + $faltantes), 1)
    $destino = Join-Path $salida "cobertura-$servicio"
    if (Test-Path $destino) { Remove-Item -Recurse -Force $destino }
    Copy-Item -Recurse 'target/site/jacoco' $destino
    $resumen += "$servicio | $pruebas | suite de pruebas $([math]::Round($suite)) s (verify completo $([math]::Round($reloj.Elapsed.TotalSeconds)) s) | cobertura de instrucciones del dominio $porcentaje % | $estado"
    Pop-Location
}
$resumen = @("Medición RQ-02 del $(Get-Date -Format s) (meta: dominio >= 70 %, suite de pruebas < 60 s)") + $resumen
[IO.File]::WriteAllLines((Join-Path $salida 'testabilidad.txt'), [string[]]$resumen, $utf8)
$resumen

# 2. Criterio invertido: la diferencia de goles se ordena al revés, se corren las pruebas del dominio y se restaura.
$calculadora = Join-Path $raiz 'estadisticas-service/src/main/java/co/edu/univalle/estadisticas/dominio/CalculadoraTabla.java'
$original = [IO.File]::ReadAllText($calculadora)
$criterio = '.thenComparing(Comparator.comparingInt(FilaTabla::diferenciaDeGoles).reversed())'
if (-not $original.Contains($criterio)) { throw 'No se encontró el criterio de diferencia de goles en CalculadoraTabla' }
try {
    [IO.File]::WriteAllText($calculadora, $original.Replace($criterio, '.thenComparing(Comparator.comparingInt(FilaTabla::diferenciaDeGoles))'), $utf8)
    Push-Location (Join-Path $raiz 'estadisticas-service')
    $log = & $Maven -B test '-Dtest=CalculadoraTablaTest' 2>&1
    Pop-Location
} finally {
    [IO.File]::WriteAllText($calculadora, $original, $utf8)
}
$fallas = $log | Select-String '<<< FAILURE!|expected|but was' | ForEach-Object { $_.Line }
$informe = @(
    "Criterio invertido el $(Get-Date -Format s): en CalculadoraTabla la diferencia de goles se ordenó de menor a mayor.",
    'Pruebas que fallaron (el nombre dice qué criterio se violó):'
) + $fallas
[IO.File]::WriteAllLines((Join-Path $salida 'criterio-invertido.txt'), [string[]]$informe, $utf8)
$informe
