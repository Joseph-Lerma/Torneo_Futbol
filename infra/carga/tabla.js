// T-13 / SCRUM-116 (RQ-01 Desempeño): 30 clientes durante 60 s pidiendo la tabla de posiciones.
// RUTA=/api/tabla mide la tabla materializada; RUTA=/api/tabla/contraste, la que recalcula en cada consulta.
import http from 'k6/http';
import { check } from 'k6';

const BASE = __ENV.BASE_URL || 'http://localhost:8082';
const RUTA = __ENV.RUTA || '/api/tabla';
const EQUIPOS = Number(__ENV.EQUIPOS || 20);

export const options = {
  vus: 30,
  duration: '60s',
  summaryTrendStats: ['avg', 'p(95)', 'max'],
  thresholds: {
    http_req_duration: ['p(95)<300'],   // latencia
    http_reqs: ['rate>=100'],           // rendimiento sostenido
    http_req_failed: ['rate==0'],       // peticiones no atendidas
    checks: ['rate==1'],                // tabla completa y ordenada, nunca vacía
  },
};

export default function () {
  const respuesta = http.get(`${BASE}${RUTA}`);
  check(respuesta, {
    'responde 200': (r) => r.status === 200,
    'trae los 20 equipos en orden': (r) => {
      const tabla = r.json();
      return tabla.length === EQUIPOS && tabla.every((fila, i) => fila.posicion === i + 1);
    },
  });
}
