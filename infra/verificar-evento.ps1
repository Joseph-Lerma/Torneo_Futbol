# HU-09 / SCRUM-73: registra un resultado 2-1 y mide cuánto tarda la tabla en cambiar.
# Uso, con todo levantado (docker compose up -d --build en infra/):
#   powershell -ExecutionPolicy Bypass -File .\verificar-evento.ps1
$ErrorActionPreference = 'Stop'
$keycloak     = 'http://localhost:8080/realms/torneo/protocol/openid-connect/token'
$torneo       = 'http://localhost:8081/api'
$estadisticas = 'http://localhost:8082/api'

$token = (Invoke-RestMethod -Method Post -Uri $keycloak -Body @{
    grant_type = 'password'; client_id = 'torneo-frontend'; username = 'organizador'; password = 'organizador'
}).access_token
$auth = @{ Authorization = "Bearer $token" }

function Enviar($metodo, $url, $cuerpo) {
    Invoke-RestMethod -Method $metodo -Uri $url -Headers $auth -ContentType 'application/json; charset=utf-8' `
        -Body ([Text.Encoding]::UTF8.GetBytes(($cuerpo | ConvertTo-Json)))
}

function Puntos($equipo) {
    $tabla = Invoke-RestMethod -Uri "$estadisticas/tabla"   # se guarda primero para recorrer fila por fila
    $fila = $tabla | Where-Object { $_.equipo -eq $equipo }
    if ($fila) { $fila.puntos } else { 0 }
}

# 1. Un partido sin resultado. Si todavía no hay calendario, se crean dos equipos de 7 y se genera.
$pendientes = Invoke-RestMethod -Uri "$torneo/partidos?estado=PROGRAMADO&size=1"
if ($pendientes.totalElements -eq 0 -and (Invoke-RestMethod -Uri "$torneo/partidos?size=1").totalElements -gt 0) {
    throw 'Ya no quedan partidos sin resultado. Reinicie las bases (docker compose down -v) y vuelva a correrlo.'
}
if ($pendientes.totalElements -eq 0) {
    foreach ($n in 1..2) {
        $equipo = Enviar Post "$torneo/equipos" @{ nombre = "E2E $n $(Get-Date -Format HHmmss)"; delegado = 'delegado' }
        foreach ($numero in 1..7) {
            Enviar Post "$torneo/equipos/$($equipo.id)/jugadores" @{
                nombre = "Jugador $numero"; documento = "E2E-$($equipo.id)-$numero"; numero = $numero } | Out-Null
        }
    }
    Enviar Post "$torneo/calendario/generar" @{} | Out-Null
    $pendientes = Invoke-RestMethod -Uri "$torneo/partidos?estado=PROGRAMADO&size=1"
}
$partido = $pendientes.content[0]
$local = (Invoke-RestMethod -Uri "$torneo/equipos/$($partido.localId)/jugadores")[0]
$visitante = (Invoke-RestMethod -Uri "$torneo/equipos/$($partido.visitanteId)/jugadores")[0]
$antesLocal = Puntos $partido.local
$antesVisitante = Puntos $partido.visitante

# 2. Resultado fijo 2-1 y espera hasta que la tabla lo refleje (máximo 10 s).
$reloj = [Diagnostics.Stopwatch]::StartNew()
Enviar Post "$torneo/partidos/$($partido.id)/resultado" @{
    golesLocal = 2; golesVisitante = 1; anotadores = @($local.id, $local.id, $visitante.id) } | Out-Null
do {
    Start-Sleep -Milliseconds 100
    $cambio = (Puntos $partido.local) -eq ($antesLocal + 3) -and (Puntos $partido.visitante) -eq $antesVisitante
} until ($cambio -or $reloj.Elapsed.TotalSeconds -gt 10)
$reloj.Stop()

$segundos = [math]::Round($reloj.Elapsed.TotalSeconds, 2)
$veredicto = if ($cambio -and $segundos -lt 5) { 'CUMPLE' } else { 'NO CUMPLE' }
"$(Get-Date -Format s)  partido $($partido.id): $($partido.local) 2-1 $($partido.visitante)  tabla actualizada en $segundos s (meta < 5 s)  $veredicto"
