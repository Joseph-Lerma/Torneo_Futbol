import { HttpClient, HttpParams } from '@angular/common/http';
import { Service, inject, signal } from '@angular/core';
import { environment } from '../../../environments/environment';

export type EstadoPartido = 'PROGRAMADO' | 'FINALIZADO';

export interface Partido {
  id: number;
  jornada: number;
  localId: number;
  local: string;
  visitanteId: number;
  visitante: string;
  fechaHora: string | null;
  escenario: string | null;
  estado: EstadoPartido;
  golesLocal: number | null;
  golesVisitante: number | null;
}

export interface Pagina<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export interface Filtros {
  jornada: number | null;
  equipoId: number | null;
  estado: EstadoPartido | null;
}

export interface EquipoResumen {
  id: number;
  nombre: string;
  tieneEscudo?: boolean;
}

/** Estado del calendario (filtros, página y resultado) en señales; los datos vienen de torneo-service. */
@Service()
export class Partidos {
  private readonly http = inject(HttpClient);
  private readonly api = environment.apiTorneo;

  readonly filtros = signal<Filtros>({ jornada: null, equipoId: null, estado: null });
  readonly pagina = signal(0);
  readonly tamano = 10;
  readonly resultado = signal<Pagina<Partido> | null>(null);
  readonly equipos = signal<EquipoResumen[]>([]);

  cargar(): void {
    let params = new HttpParams().set('page', this.pagina()).set('size', this.tamano);
    for (const [clave, valor] of Object.entries(this.filtros())) {
      if (valor !== null) {
        params = params.set(clave, valor);
      }
    }
    this.http.get<Pagina<Partido>>(`${this.api}/partidos`, { params }).subscribe((p) => this.resultado.set(p));
  }

  /** Cambiar un filtro vuelve a la primera página. */
  filtrar(cambio: Partial<Filtros>): void {
    this.filtros.update((f) => ({ ...f, ...cambio }));
    this.irA(0);
  }

  irA(pagina: number): void {
    this.pagina.set(pagina);
    this.cargar();
  }

  cargarEquipos(): void {
    this.http
      .get<Pagina<EquipoResumen>>(`${this.api}/equipos`, { params: { size: 100, sort: 'nombre' } })
      .subscribe((p) => this.equipos.set(p.content));
  }
}
