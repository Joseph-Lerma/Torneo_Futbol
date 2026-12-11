# T-11 / SCRUM-108: carga el torneo grande de la prueba de desempeño (RQ-01) con un solo comando:
# 20 equipos de 7 jugadores, el calendario de 190 partidos y el resultado de todos ellos.
# Se corre con todo levantado y la base vacía (docker compose down -v; docker compose up -d --build):
#   powershell -ExecutionPolicy Bypass -File .\sembrar-torneo.ps1
param(
    [int]$Equipos = 20,
    [string]$Keycloak = 'http://localhost:8080/realms/torneo/protocol/openid-connect/token',
    [string]$Torneo = 'http://localhost:8081/api',
    [string]$Estadisticas = 'http://localhost:8082/api'
)
$ErrorActionPreference = 'Stop'

$token = (Invoke-RestMethod -Method Post -Uri $Keycloak -Body @{
    grant_type = 'password'; client_id = 'torneo-frontend'; username = 'organizador'; password = 'organizador'
}).access_token
$auth = @{ Authorization = "Bearer $token" }

function Enviar($url, $cuerpo) {
    Invoke-RestMethod -Method Post -Uri $url -Headers $auth -ContentType 'application/json; charset=utf-8' `
        -Body ([Text.Encoding]::UTF8.GetBytes(($cuerpo | ConvertTo-Json)))
}

$reloj = [Diagnostics.Stopwatch]::StartNew()
$jugadores = @{}   # equipoId -> ids de sus 7 jugadores
foreach ($n in 1..$Equipos) {
    $equipo = Enviar "$Torneo/equipos" @{ nombre = ('Equipo {0:D2}' -f $n); delegado = "delegado$n" }
    $jugadores[[long]$equipo.id] = @(foreach ($numero in 1..7) {
        (Enviar "$Torneo/equipos/$($equipo.id)/jugadores" @{
            nombre = "Jugador $numero del $n"; documento = "SIEMBRA-$n-$numero"; numero = $numero }).id
    })
}
$calendario = Enviar "$Torneo/calendario/generar" @{}
"Equipos: $Equipos. Calendario: $($calendario.jornadas) jornadas, $($calendario.partidos) partidos."

$partidos = (Invoke-RestMethod -Uri "$Torneo/partidos?size=1000").content
foreach ($p in $partidos) {
    # marcador fijo según el id, para que dos siembras den la misma tabla
    $gl = $p.id % 4
    $gv = ($p.id * 7) % 3
    $anotadores = @()
    for ($i = 0; $i -lt $gl; $i++) { $anotadores += $jugadores[[long]$p.localId][$i % 7] }
    for ($i = 0; $i -lt $gv; $i++) { $anotadores += $jugadores[[long]$p.visitanteId][$i % 7] }
    Enviar "$Torneo/partidos/$($p.id)/resultado" @{ golesLocal = $gl; golesVisitante = $gv; anotadores = $anotadores } | Out-Null
}
"Resultados registrados: $($partidos.Count)."

# La tabla se arma con los eventos; se espera a que estadisticas-service los haya consumido todos.
$esperados = $partidos.Count * 2
do {
    Start-Sleep -Seconds 1
    $tabla = Invoke-RestMethod -Uri "$Estadisticas/tabla"   # se guarda primero para recorrer fila por fila
    $jugados = ($tabla | Measure-Object -Property jugados -Sum).Sum
} until ($jugados -ge $esperados -or $reloj.Elapsed.TotalMinutes -gt 5)
"Tabla de posiciones: $jugados de $esperados partidos-equipo sumados. Tiempo total: $([math]::Round($reloj.Elapsed.TotalSeconds)) s."
