# RQ-03 · Seguridad: matriz de autorización

Ejecutado el 2026-12-11 00:11 contra http://localhost:8081/api con tokens reales de Keycloak (usuarios organizador y delegado; el delegado es del equipo 1).

| # | Operación | Rol | Esperado | Obtenido | ¿Coincide? |
|---|---|---|---|---|---|
| 1 | Consultar calendario, resultados y tablas | delegado | permitido | 200 | sí |
| 2 | Consultar calendario, resultados y tablas | organizador | permitido | 200 | sí |
| 3 | Inscribir un equipo | delegado | 403 | 403 | sí |
| 4 | Inscribir un equipo | organizador | permitido | 201 | sí |
| 5 | Inscribir un jugador en el equipo propio | delegado | permitido | 201 | sí |
| 6 | Inscribir un jugador en el equipo propio | organizador | permitido | 201 | sí |
| 7 | Inscribir un jugador en otro equipo (suplantación) | delegado | 403 | 403 | sí |
| 8 | Inscribir un jugador en otro equipo (suplantación) | organizador | permitido | 201 | sí |
| 9 | Generar el calendario | delegado | 403 | 403 | sí |
| 10 | Generar el calendario | organizador | permitido | 409 | sí |
| 11 | Reprogramar un partido | delegado | 403 | 403 | sí |
| 12 | Reprogramar un partido | organizador | permitido | 409 | sí |
| 13 | Registrar el resultado | delegado | 403 | 403 | sí |
| 14 | Registrar el resultado | organizador | permitido | 409 | sí |
| 15 | Corregir un resultado ya registrado | delegado | 403 | 403 | sí |
| 16 | Corregir un resultado ya registrado | organizador | permitido | 409 | sí |
| 17 | Generar el calendario sin token | (ninguno) | 401 | 401 | sí |

Todas coinciden: sí.
Registro de intentos rechazados: `docker compose logs torneo-service | Select-String "Acceso rechazado"` debe mostrar las seis peticiones 403 del delegado y la 401 sin token.

## Registro de intentos rechazados

Salida de `docker compose logs torneo-service | Select-String "Acceso rechazado"` tras la ejecución (lo escribe `RegistroRechazos`):

```
2026-12-11T05:11:21.169Z WARN seguridad.rechazos : Acceso rechazado 403 usuario=delegado operacion=POST recurso=/api/equipos
2026-12-11T05:11:21.508Z WARN seguridad.rechazos : Acceso rechazado 403 usuario=delegado operacion=POST recurso=/api/equipos/2/jugadores
2026-12-11T05:11:21.592Z WARN seguridad.rechazos : Acceso rechazado 403 usuario=delegado operacion=POST recurso=/api/calendario/generar
2026-12-11T05:11:21.669Z WARN seguridad.rechazos : Acceso rechazado 403 usuario=delegado operacion=PUT recurso=/api/partidos/1/programacion
2026-12-11T05:11:21.772Z WARN seguridad.rechazos : Acceso rechazado 403 usuario=delegado operacion=POST recurso=/api/partidos/1/resultado
2026-12-11T05:11:21.873Z WARN seguridad.rechazos : Acceso rechazado 403 usuario=delegado operacion=PUT recurso=/api/partidos/1/resultado
2026-12-11T05:11:21.957Z WARN seguridad.rechazos : Acceso rechazado 401 usuario=anonimo operacion=POST recurso=/api/calendario/generar
```

Las seis peticiones del delegado a operaciones del organizador (incluida la suplantación sobre el equipo 2) y la petición sin token quedan registradas con usuario, operación, recurso y fecha.
