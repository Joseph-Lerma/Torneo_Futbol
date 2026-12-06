import { HttpClient } from '@angular/common/http';
import { Service, inject, signal } from '@angular/core';
import { environment } from '../../../environments/environment';

export interface FilaTabla {
  posicion: number;
  equipoId: number;
  equipo: string;
  jugados: number;
  ganados: number;
  empatados: number;
  perdidos: number;
  golesAFavor: number;
  golesEnContra: number;
  diferenciaGoles: number;
  puntos: number;
}

export interface Goleador {
  posicion: number;
  jugadorId: number;
  nombre: string;
  numero: number;
  equipo: string;
  goles: number;
}

/** Tabla de posiciones y goleadores tal como las entrega estadisticas-service. */
@Service()
export class Estadisticas {
  private readonly http = inject(HttpClient);
  private readonly api = environment.apiEstadisticas;

  readonly posiciones = signal<FilaTabla[]>([]);
  readonly goleadores = signal<Goleador[]>([]);

  refrescar(): void {
    this.http.get<FilaTabla[]>(`${this.api}/tabla`).subscribe((f) => this.posiciones.set(f));
    this.http.get<Goleador[]>(`${this.api}/goleadores`).subscribe((g) => this.goleadores.set(g));
  }
}
