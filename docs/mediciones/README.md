# Mediciones de los escenarios de calidad

Resultados medidos de los tres requisitos de calidad del proyecto y el procedimiento para repetir
cada medición. Las salidas completas de cada herramienta están en esta misma carpeta.

## Resultados

| Requisito | Medida | Meta | Resultado medido | Evidencia | ¿Cumple? |
|---|---|---|---|---|---|
| RQ-01 Desempeño | Latencia p95 de `GET /api/tabla` con 30 clientes durante 60 s | < 300 ms | **7,6 ms** (promedio 4,5 ms) | `desempeno.md`, `k6-materializada.txt` | Sí |
| RQ-01 Desempeño | Peticiones por segundo sostenidas | ≥ 100 | **6091** | `desempeno.md` | Sí |
| RQ-01 Desempeño | Peticiones no atendidas | 0 % | **0 %** | `desempeno.md` | Sí |
| RQ-01 Desempeño | Contraste: misma carga contra `GET /api/tabla/contraste` | se registra | p95 31,8 ms (promedio 17,3 ms), 1699,7 peticiones/s, 0 % errores: la materializada es 4,2 veces más rápida en p95 | `desempeno.md`, `k6-contraste.txt` | — |
| RQ-01 Desempeño | Tiempo entre registrar un resultado y ver la tabla cambiada (RF-07) | < 5 s | _pendiente_ | `evento-e2e.txt` | _pendiente_ |
| RQ-02 Testabilidad | Cobertura de instrucciones de la capa de dominio, por servicio | ≥ 70 % | torneo-service **100 %** · estadisticas-service **96,4 %** | `testabilidad.txt`, `cobertura-*/index.html` | Sí |
| RQ-02 Testabilidad | Tiempo de la suite completa, por servicio | < 60 s | torneo-service **50 s** (59 pruebas) · estadisticas-service **25 s** (31 pruebas) | `testabilidad.txt` | Sí |
| RQ-02 Testabilidad | Al invertir un criterio de desempate falla una prueba que lo nombra | al menos una | Al invertir la diferencia de goles falla `desempataPorDiferenciaDeGoles` | `criterio-invertido.txt` | Sí |
| RQ-03 Seguridad | Las seis operaciones del organizador con token de delegado | 6 de 6 con 403 | **6 de 6 con 403** (17 de 17 filas de la matriz coinciden) | `seguridad.md` | Sí |
| RQ-03 Seguridad | Delegado que cambia el id de equipo | 403 | **403** | `seguridad.md` (fila 7) | Sí |
| RQ-03 Seguridad | Intentos rechazados en el registro | 6 de 6 | **6 de 6** (más el 401 sin token) | `rechazos.txt` | Sí |
| RQ-03 Seguridad | Petición sin token | 401 | **401** | `seguridad.md` (fila 17) | Sí |

Fechas de medición: RQ-01 el 2026-12-09, RQ-02 el 2026-12-10 y RQ-03 el 2026-12-11. La fila de RF-07
sigue _pendiente_: se completa corriendo `verificar-evento.ps1` como indica la sección de RQ-01.

## Cómo repetir cada medición

Todo en PowerShell, con Docker Desktop abierto. Los guiones están en `infra/`.

### RQ-01 · Desempeño

```powershell
cd infra
docker compose down -v
docker compose up -d --build
powershell -ExecutionPolicy Bypass -File .\verificar-evento.ps1 | Out-File -Encoding utf8 ..\docs\mediciones\evento-e2e.txt
docker compose down -v
docker compose up -d --build
powershell -ExecutionPolicy Bypass -File .\sembrar-torneo.ps1
powershell -ExecutionPolicy Bypass -File .\medir-desempeno.ps1
```

`verificar-evento.ps1` mide RF-07 con un partido 2-1. `sembrar-torneo.ps1` carga 20 equipos y 190
partidos finalizados (el torneo del escenario). `medir-desempeno.ps1` corre `carga/tabla.js` con k6
(30 clientes, 60 s) contra la tabla materializada y contra la de contraste, y escribe `desempeno.md`
con p95, promedio, peticiones por segundo y errores de las dos. Si k6 no está instalado usa la
imagen `grafana/k6` de Docker.

### RQ-02 · Testabilidad

```powershell
powershell -ExecutionPolicy Bypass -File .\infra\medir-testabilidad.ps1
```

Desde la raíz del repositorio. Corre `mvnw verify` en los dos servicios (JaCoCo genera la cobertura y
la construcción falla si el dominio baja del 70 %), copia los informes a `cobertura-torneo-service/`
y `cobertura-estadisticas-service/`, guarda el tiempo en `testabilidad.txt`, invierte el criterio de
diferencia de goles en `CalculadoraTabla`, corre sus pruebas, guarda en `criterio-invertido.txt`
cuál falló y deja el código como estaba.

### RQ-03 · Seguridad

```powershell
cd infra
powershell -ExecutionPolicy Bypass -File .\matriz-autorizacion.ps1
docker compose logs torneo-service | Select-String "Acceso rechazado" | Out-File -Encoding utf8 ..\docs\mediciones\rechazos.txt
```

Con el torneo sembrado. Pide un token de cada rol a Keycloak, ejecuta las 16 peticiones de la matriz
(8 operaciones por 2 roles, incluida la suplantación con el id de otro equipo) y una sin token, y escribe
`seguridad.md` con esperado frente a obtenido. El registro de rechazos debe tener las seis peticiones
403 del delegado. Las pruebas automáticas equivalentes son `SeguridadTests`, `SeguridadPorRolTests` y
`FronteraDelegadoTests` en `torneo-service`.
