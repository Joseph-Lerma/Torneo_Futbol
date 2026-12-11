/**
 * Direcciones para el despliegue (Kubernetes / Azure). Todo sale por el mismo dominio:
 *   /auth  -> Keycloak      /api/tabla, /api/goleadores -> estadisticas-service
 *   /api/* -> torneo-service (el resto)
 * Como son rutas relativas al dominio, la misma imagen sirve para cualquier dominio.
 */
export const environment = {
  keycloak: {
    url: `${window.location.origin}/auth`,
    realm: 'torneo',
    clientId: 'torneo-frontend',
  },
  apiTorneo: '/api',
  apiEstadisticas: '/api',
};
