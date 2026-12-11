/** Direcciones que ve el navegador: Keycloak y los dos servicios publicados por el compose. */
export const environment = {
  keycloak: {
    url: 'http://localhost:8080',
    realm: 'torneo',
    clientId: 'torneo-frontend',
  },
  apiTorneo: 'http://localhost:8081/api',
  apiEstadisticas: 'http://localhost:8082/api',
};