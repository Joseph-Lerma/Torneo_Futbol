# T-13 / SCRUM-116 (RQ-01 Desempeño): corre k6 contra la tabla materializada y contra la de contraste
# y arma la tabla comparativa en docs/mediciones/desempeno.md. Antes: sistema levantado y torneo sembrado
# (sembrar-torneo.ps1). Usa k6 si está instalado; si no, la imagen grafana/k6 de Docker.
#   powershell -ExecutionPolicy Bypass -File .\infra\medir-desempeno.ps1
param([string]$Base = 'http://localhost:8082')
$ErrorActionPreference = 'Stop'
$raiz = Split-Path $PSScriptRoot -Parent
$salida = Join-Path $raiz 'docs/mediciones'
New-Item -ItemType Directory -Force $salida | Out-Null

function Medir($nombre, $ruta) {
    $resumen = "k6-$nombre.json"
    if (Get-Command k6 -ErrorAction SilentlyContinue) {
        $log = & k6 run --summary-export (Join-Path $salida $resumen) -e BASE_URL=$Base -e RUTA=$ruta (Join-Path $PSScriptRoot 'carga/tabla.js') 2>&1
    } else {
        $baseDocker = $Base -replace 'localhost', 'host.docker.internal'
        $log = & docker run --rm -v "${raiz}:/repo" grafana/k6 run --summary-export "/repo/docs/mediciones/$resumen" `
            -e BASE_URL=$baseDocker -e RUTA=$ruta /repo/infra/carga/tabla.js 2>&1
    }
    $log | Out-File -Encoding utf8 (Join-Path $salida "k6-$nombre.txt")
    $m = (Get-Content -Raw (Join-Path $salida $resumen) | ConvertFrom-Json).metrics
    [pscustomobject]@{
        Version  = $nombre
        P95      = [math]::Round($m.http_req_duration.'p(95)', 1)
        Promedio = [math]::Round($m.http_req_duration.avg, 1)
        PorSeg   = [math]::Round($m.http_reqs.rate, 1)
        Errores  = [math]::Round(100 * $m.http_req_failed.value, 2)
    }
}

$materializada = Medir 'materializada' '/api/tabla'
$contraste = Medir 'contraste' '/api/tabla/contraste'
$cumple = ($materializada.P95 -lt 300) -and ($materializada.PorSeg -ge 100) -and ($materializada.Errores -eq 0)

$tabla = @(
    "# RQ-01 · Desempeño: tabla materializada frente a recalcular en cada consulta",
    '',
    "Medido el $(Get-Date -Format 'yyyy-MM-dd HH:mm') con k6: 30 clientes durante 60 s contra $Base, torneo de 20 equipos y 190 partidos finalizados.",
    '',
    '| Versión | p95 (ms) | Promedio (ms) | Peticiones por segundo | Errores (%) |',
    '|---|---|---|---|---|'
)
foreach ($v in $materializada, $contraste) {
    $tabla += "| $($v.Version) | $($v.P95) | $($v.Promedio) | $($v.PorSeg) | $($v.Errores) |"
}
$tabla += ''
$tabla += "Diferencia: la materializada tiene un p95 $([math]::Round($contraste.P95 / [math]::Max($materializada.P95, 0.1), 1)) veces menor y atiende $([math]::Round($materializada.PorSeg - $contraste.PorSeg)) peticiones por segundo más que la de contraste."
$tabla += "Meta de la materializada (p95 < 300 ms, al menos 100 por segundo, 0 % errores): $(if ($cumple) { 'CUMPLE' } else { 'NO CUMPLE' })."
$tabla += ''
$tabla += 'Salidas completas: `k6-materializada.txt` y `k6-contraste.txt`.'
[IO.File]::WriteAllLines((Join-Path $salida 'desempeno.md'), [string[]]$tabla, (New-Object Text.UTF8Encoding $false))
$tabla
