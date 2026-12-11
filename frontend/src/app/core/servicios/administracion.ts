import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { environment } from '../../../environments/environment';
import { EquipoResumen, Pagina, Partido } from './partidos';

/** posicion y puntos los trae torneo-service de estadisticas-service; null si aún no hay datos. */
export interface EquipoDetalle {
  id: number;
  nombre: string;
  delegado: string;
  tieneEscudo: boolean;
  posicion: number | null;
  puntos: number | null;
}

/** Respuesta de la inscripción: si se creó la cuenta del delegado, trae su contraseña temporal (se muestra una vez). */
export interface EquipoInscrito {
  id: number;
  nombre: string;
  delegado: string;
  correoDelegado: string | null;
  contrasenaTemporal: string | null;
}

export interface Jugador {
  id: number;
  nombre: string;
  documento: string;
  numero: number;
  equipoId: number;
  tieneFoto: boolean;
}

/** Escrituras de la vista de administración. No valida nada: las reglas las aplica el backend. */
@Service()
export class Administracion {
  private readonly http = inject(HttpClient);
  private readonly api = environment.apiTorneo;

  /** Inscribe el equipo; con el correo, torneo-service crea en Keycloak la cuenta del delegado. */
  crearEquipo(nombre: string, delegado: string, correoDelegado: string): Observable<EquipoInscrito> {
    return this.http.post<EquipoInscrito>(`${this.api}/equipos`, { nombre, delegado, correoDelegado });
  }

  subirEscudo(equipoId: number, archivo: File): Observable<unknown> {
    return this.http.post(`${this.api}/equipos/${equipoId}/escudo`, this.formulario(archivo));
  }

  inscribirJugador(equipoId: number, nombre: string, documento: string, numero: number): Observable<Jugador> {
    return this.http.post<Jugador>(`${this.api}/equipos/${equipoId}/jugadores`, { nombre, documento, numero });
  }

  subirFoto(jugadorId: number, archivo: File): Observable<unknown> {
    return this.http.post(`${this.api}/jugadores/${jugadorId}/foto`, this.formulario(archivo));
  }

  equipo(equipoId: number): Observable<EquipoDetalle> {
    return this.http.get<EquipoDetalle>(`${this.api}/equipos/${equipoId}`);
  }

  /** Los equipos que ya pueden entrar al calendario, según el backend. */
  habilitados(): Observable<EquipoResumen[]> {
    return this.http.get<EquipoResumen[]>(`${this.api}/equipos/habilitados`);
  }

  plantilla(equipoId: number): Observable<Jugador[]> {
    return this.http.get<Jugador[]>(`${this.api}/equipos/${equipoId}/jugadores`);
  }

  generarCalendario(): Observable<{ jornadas: number; partidos: number }> {
    return this.http.post<{ jornadas: number; partidos: number }>(`${this.api}/calendario/generar`, {});
  }

  partidosSinResultado(): Observable<Partido[]> {
    return this.http
      .get<Pagina<Partido>>(`${this.api}/partidos`, { params: { estado: 'PROGRAMADO', size: 1000 } })
      .pipe(map((p) => p.content));
  }

  partidosFinalizados(): Observable<Partido[]> {
    return this.http
      .get<Pagina<Partido>>(`${this.api}/partidos`, { params: { estado: 'FINALIZADO', size: 1000 } })
      .pipe(map((p) => p.content));
  }

  programar(partidoId: number, fechaHora: string, escenario: string): Observable<Partido> {
    return this.http.put<Partido>(`${this.api}/partidos/${partidoId}/programacion`, { fechaHora, escenario });
  }

  registrarResultado(partidoId: number, golesLocal: number, golesVisitante: number, anotadores: number[]): Observable<Partido> {
    return this.http.post<Partido>(`${this.api}/partidos/${partidoId}/resultado`, { golesLocal, golesVisitante, anotadores });
  }

  /** RF-11: reemplaza el resultado de un partido ya finalizado; el backend reajusta las tablas. */
  corregirResultado(partidoId: number, golesLocal: number, golesVisitante: number, anotadores: number[]): Observable<Partido> {
    return this.http.put<Partido>(`${this.api}/partidos/${partidoId}/resultado`, { golesLocal, golesVisitante, anotadores });
  }

  private formulario(archivo: File): FormData {
    const datos = new FormData();
    datos.append('archivo', archivo);
    return datos;
  }
}

/** El mensaje que devuelve el backend (ApiError), con el detalle por campo si lo trae. */
export function mensajeDeError(error: HttpErrorResponse): string {
  const cuerpo = error.error as { mensaje?: string; detalles?: Record<string, string> } | null;
  const detalles = Object.entries(cuerpo?.detalles ?? {}).map(([campo, msg]) => `${campo}: ${msg}`);
  const mensaje = cuerpo?.mensaje ?? 'No se pudo completar la operación';
  return detalles.length ? `${mensaje} (${detalles.join('; ')})` : mensaje;
}
