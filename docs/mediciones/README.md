# Mediciones de los requisitos de calidad

Resultados de los tres escenarios del enunciado y el procedimiento para repetir cada uno.
Cada guion deja su evidencia en esta carpeta; ningún número de esta página se copia a mano de una
captura de pantalla.

## Resultados

| Escenario | Meta | Resultado medido | ¿Cumple? | Evidencia |
|---|---|---|---|---|
| **RQ-01 Desempeño** (atributo asignado) · 30 clientes, 60 s, torneo de 20 equipos y 190 partidos | p95 < 300 ms · ≥ 100 peticiones/s · 0 % sin atender | Tabla materializada: **p95 7,6 ms**, promedio 4,5 ms, **6091 peticiones/s**, **0 %** errores. Contraste (recalcula en cada consulta): p95 31,8 ms, 1699,7 peticiones/s, 0 % errores | Sí | [`desempeno.md`](desempeno.md), [`k6-materializada.txt`](k6-materializada.txt), [`k6-contraste.txt`](k6-contraste.txt) |
| **RQ-02 Testabilidad** · capa de dominio de los dos servicios, sin servicios externos | Cobertura de instrucciones del dominio ≥ 70 % · suite < 60 s · un caso por criterio de desempate · al invertir un criterio falla una prueba que lo nombra | torneo-service: **100 %**, 59 pruebas en **50 s**. estadisticas-service: **96,4 %**, 31 pruebas en **25 s**. Al invertir la diferencia de goles falla `desempataPorDiferenciaDeGoles` | Sí | [`testabilidad.txt`](testabilidad.txt), [`criterio-invertido.txt`](criterio-invertido.txt), informes JaCoCo en [`cobertura-torneo-service/`](cobertura-torneo-service/index.html) y [`cobertura-estadisticas-service/`](cobertura-estadisticas-service/index.html) |
| **RQ-03 Seguridad** · delegado con token válido contra las operaciones del organizador | Las 6 operaciones del organizador responden 403 · cambiar el id de equipo no permite escribir en otro · los rechazos quedan registrados · sin token responde 401 | Medido el 2026-12-11: **17 de 17** respuestas coinciden con la matriz. Las **6** operaciones del organizador pedidas por el delegado responden **403**, incluida la suplantación sobre el equipo 2. Sin token responde **401**. Los **7** rechazos quedan en el registro con usuario, operación y recurso | Sí | [`seguridad.md`](seguridad.md) y las pruebas `SeguridadPorRolTests`, `FronteraDelegadoTests` y `RegistroRechazosTests` |

## Cómo repetir las mediciones

Todo se corre en PowerShell desde la **raíz del repositorio**, con Docker Desktop abierto.

### 0. Sistema limpio y torneo sembrado (para RQ-01 y RQ-03)

```powershell
cd infra
docker compose down -v
docker compose up -d --build
# Esperar ~1 minuto a que Keycloak y los servicios terminen de arrancar
powershell -ExecutionPolicy Bypass -File .\sembrar-torneo.ps1
cd ..
```

`sembrar-torneo.ps1` carga 20 equipos de 7 jugadores, genera los 190 partidos y registra el
resultado de todos. Es la carga que exige el escenario de desempeño.

### RQ-01 Desempeño

```powershell
powershell -ExecutionPolicy Bypass -File .\infra\medir-desempeno.ps1
```

Corre k6 (30 clientes, 60 s, guion `infra/carga/tabla.js`) contra `GET /api/tabla`, la tabla
materializada, y contra `GET /api/tabla/contraste`, que recalcula recorriendo los partidos en cada
consulta. Si k6 no está instalado usa la imagen `grafana/k6`. Reescribe `desempeno.md`,
`k6-*.json` y `k6-*.txt`.

### RQ-03 Seguridad

```powershell
cd infra
powershell -ExecutionPolicy Bypass -File .\matriz-autorizacion.ps1
docker compose logs torneo-service | Select-String "Acceso rechazado"
cd ..
```

El guion pide un token real de cada rol a Keycloak (`organizador` y `delegado`; el delegado es del
equipo 1). Ejecuta las 16 peticiones de la matriz (8 operaciones × 2 roles), incluido el intento de
suplantación: el delegado inscribe un jugador en el equipo 2. Agrega una petición sin token y
escribe la tabla de esperado frente a obtenido en `seguridad.md`. El segundo comando muestra el
registro de intentos rechazados que deja `RegistroRechazos`.

Los cuerpos de resultado del guion no cuadran a propósito: cuando la autorización deja pasar al
organizador, el servicio responde 409 y no cambia ningún dato.

### RQ-02 Testabilidad

No necesita el sistema levantado; Docker solo hace falta para las pruebas de integración
(Testcontainers).

```powershell
powershell -ExecutionPolicy Bypass -File .\infra\medir-testabilidad.ps1
```

Corre `mvnw verify` en los dos servicios y anota pruebas, tiempo de la suite y cobertura del dominio
en `testabilidad.txt`. Copia los informes JaCoCo a `cobertura-*/` e invierte temporalmente el
criterio de diferencia de goles en `CalculadoraTabla` para dejar en `criterio-invertido.txt` la
prueba que falla. Después deja el código como estaba.

### Evidencia adicional: RF-07 (tabla actualizada en menos de 5 s)

```powershell
cd infra
powershell -ExecutionPolicy Bypass -File .\verificar-evento.ps1
cd ..
```

Registra un resultado 2-1 y mide cuánto tarda la tabla de estadisticas-service en reflejarlo.
