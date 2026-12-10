# RQ-01 · Desempeño: tabla materializada frente a recalcular en cada consulta

Medido el 2026-12-09 02:04 con k6: 30 clientes durante 60 s contra http://localhost:8082, torneo de 20 equipos y 190 partidos finalizados.

| Versión | p95 (ms) | Promedio (ms) | Peticiones por segundo | Errores (%) |
|---|---|---|---|---|
| materializada | 7.6 | 4.5 | 6091 | 0 |
| contraste | 31.8 | 17.3 | 1699.7 | 0 |

Diferencia: la materializada tiene un p95 4.2 veces menor y atiende 4391 peticiones por segundo más que la de contraste.
Meta de la materializada (p95 < 300 ms, al menos 100 por segundo, 0 % errores): CUMPLE.

Salidas completas: `k6-materializada.txt` y `k6-contraste.txt`.
