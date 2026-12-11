import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { environment } from '../../../environments/environment';
import { EquipoResumen, Pagina, Partido } from './partidos';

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

  crearEquipo(nombre: string, delegado: string): Observable<EquipoResumen> {
    return this.http.post<EquipoResumen>(`${this.api}/equipos`, { nombre, delegado });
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

  programar(partidoId: number, fechaHora: string, escenario: string): Observable<Partido> {
    return this.http.put<Partido>(`${this.api}/partidos/${partidoId}/programacion`, { fechaHora, escenario });
  }

  registrarResultado(partidoId: number, golesLocal: number, golesVisitante: number, anotadores: number[]): Observable<Partido> {
    return this.http.post<Partido>(`${this.api}/partidos/${partidoId}/resultado`, { golesLocal, golesVisitante, anotadores });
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
