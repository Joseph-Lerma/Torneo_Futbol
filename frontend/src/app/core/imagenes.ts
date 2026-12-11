import { environment } from '../../environments/environment';

/** Direcciones públicas de las imágenes que guarda torneo-service en MinIO (se leen sin token). */
export const urlEscudo = (equipoId: number) => `${environment.apiTorneo}/equipos/${equipoId}/escudo`;
export const urlFoto = (jugadorId: number) => `${environment.apiTorneo}/jugadores/${jugadorId}/foto`;
