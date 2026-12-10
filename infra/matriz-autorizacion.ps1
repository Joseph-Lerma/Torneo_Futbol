# T-09 / SCRUM-100 (RQ-03 Seguridad): pide un token de cada rol a Keycloak y ejecuta las 16 peticiones de la
# matriz de autorización (8 operaciones x 2 roles), incluido el delegado que cambia el id de equipo, más una sin
# token. Deja la tabla de esperado frente a obtenido en docs/mediciones/seguridad.md.
# Con todo levantado y el torneo sembrado (sembrar-torneo.ps1), desde infra/:
#   powershell -ExecutionPolicy Bypass -File .\matriz-autorizacion.ps1
param(
    [string]$Keycloak = 'http://localhost:8080/realms/torneo/protocol/openid-connect/token',
    [string]$Torneo = 'http://localhost:8081/api'
)
$ErrorActionPreference = 'Stop'

function Token($usuario) {
    (Invoke-RestMethod -Method Post -Uri $Keycloak -Body @{
        grant_type = 'password'; client_id = 'torneo-frontend'; username = $usuario; password = $usuario
    }).access_token
}

# Devuelve solo el código HTTP, también cuando es un error.
function Codigo($metodo, $url, $token, $cuerpo) {
    $cabeceras = @{}
    if ($token) { $cabeceras.Authorization = "Bearer $token" }
    $parametros = @{ Method = $metodo; Uri = $url; Headers = $cabeceras; UseBasicParsing = $true }
    if ($null -ne $cuerpo) {
        $parametros.ContentType = 'application/json; charset=utf-8'
        $parametros.Body = [Text.Encoding]::UTF8.GetBytes(($cuerpo | ConvertTo-Json))
    }
    try { (Invoke-WebRequest @parametros).StatusCode }
    catch { [int]$_.Exception.Response.StatusCode }
}

$tokens = @{ organizador = Token 'organizador'; delegado = Token 'delegado' }
$equipoDelegado = 1   # el equipo_id del usuario delegado en realm.json
$otroEquipo = 2
$partido = (Invoke-RestMethod -Uri "$Torneo/partidos?size=1").content[0].id
$sello = Get-Date -Format 'HHmmss'
# Los cuerpos de resultado no cuadran a propósito: si la autorización deja pasar, el servicio responde 409 y no cambia nada.
$resultado = @{ golesLocal = 1; golesVisitante = 0; anotadores = @() }

$operaciones = @(
    @{ Nombre = 'Consultar calendario, resultados y tablas'; Delegado = $true;  Metodo = 'GET';  Url = "$Torneo/partidos" },
    @{ Nombre = 'Inscribir un equipo';                        Delegado = $false; Metodo = 'POST'; Url = "$Torneo/equipos"
       Cuerpo = { param($rol) @{ nombre = "Matriz $rol $sello"; delegado = 'delegado' } } },
    @{ Nombre = 'Inscribir un jugador en el equipo propio';   Delegado = $true;  Metodo = 'POST'; Url = "$Torneo/equipos/$equipoDelegado/jugadores"
       Cuerpo = { param($rol) @{ nombre = 'Matriz'; documento = "MP-$rol-$sello"; numero = $(if ($rol -eq 'delegado') { 30 } else { 31 }) } } },
    @{ Nombre = 'Inscribir un jugador en otro equipo (suplantación)'; Delegado = $false; Metodo = 'POST'; Url = "$Torneo/equipos/$otroEquipo/jugadores"
       Cuerpo = { param($rol) @{ nombre = 'Matriz'; documento = "MO-$rol-$sello"; numero = $(if ($rol -eq 'delegado') { 32 } else { 33 }) } } },
    @{ Nombre = 'Generar el calendario';                      Delegado = $false; Metodo = 'POST'; Url = "$Torneo/calendario/generar"; Cuerpo = { @{} } },
    @{ Nombre = 'Reprogramar un partido';                     Delegado = $false; Metodo = 'PUT';  Url = "$Torneo/partidos/$partido/programacion"
       Cuerpo = { @{ fechaHora = '2026-12-12T15:00:00'; escenario = 'Cancha 1' } } },
    @{ Nombre = 'Registrar el resultado';                     Delegado = $false; Metodo = 'POST'; Url = "$Torneo/partidos/$partido/resultado"; Cuerpo = { $resultado } },
    @{ Nombre = 'Corregir un resultado ya registrado';        Delegado = $false; Metodo = 'PUT';  Url = "$Torneo/partidos/$partido/resultado"; Cuerpo = { $resultado } }
)

$filas = @()
$n = 0
foreach ($op in $operaciones) {
    foreach ($rol in 'delegado', 'organizador') {
        $n++
        $permitido = ($rol -eq 'organizador') -or $op.Delegado
        $cuerpo = if ($op.Cuerpo) { & $op.Cuerpo $rol } else { $null }
        $obtenido = Codigo $op.Metodo $op.Url $tokens[$rol] $cuerpo
        # «permitido» = la autorización deja pasar (puede responder 200, 201 o 409 por una regla de negocio)
        $coincide = if ($permitido) { $obtenido -notin 401, 403 } else { $obtenido -eq 403 }
        $filas += "| $n | $($op.Nombre) | $rol | $(if ($permitido) { 'permitido' } else { '403' }) | $obtenido | $(if ($coincide) { 'sí' } else { 'NO' }) |"
    }
}
$sinToken = Codigo 'POST' "$Torneo/calendario/generar" $null @{}
$filas += "| 17 | Generar el calendario sin token | (ninguno) | 401 | $sinToken | $(if ($sinToken -eq 401) { 'sí' } else { 'NO' }) |"

$informe = @(
    '# RQ-03 · Seguridad: matriz de autorización',
    '',
    "Ejecutado el $(Get-Date -Format 'yyyy-MM-dd HH:mm') contra $Torneo con tokens reales de Keycloak (usuarios organizador y delegado; el delegado es del equipo $equipoDelegado).",
    '',
    '| # | Operación | Rol | Esperado | Obtenido | ¿Coincide? |',
    '|---|---|---|---|---|---|'
) + $filas + @(
    '',
    "Todas coinciden: $(if ($filas -match '\| NO \|$') { 'NO' } else { 'sí' }).",
    'Registro de intentos rechazados: `docker compose logs torneo-service | Select-String "Acceso rechazado"` debe mostrar las seis peticiones 403 del delegado y la 401 sin token.'
)
$destino = Join-Path (Split-Path $PSScriptRoot -Parent) 'docs/mediciones'
New-Item -ItemType Directory -Force $destino | Out-Null
[IO.File]::WriteAllLines((Join-Path $destino 'seguridad.md'), [string[]]$informe, (New-Object Text.UTF8Encoding $false))
$informe
