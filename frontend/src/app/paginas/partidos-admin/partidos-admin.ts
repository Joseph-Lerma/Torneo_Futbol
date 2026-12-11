import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { Administracion, Jugador, mensajeDeError } from '../../core/servicios/administracion';
import { Partido } from '../../core/servicios/partidos';

/** HU-16 / SCRUM-107: el organizador genera el calendario, programa partidos y registra resultados. */
@Component({
  selector: 'app-partidos-admin',
  styleUrl: './partidos-admin.css',
  templateUrl: './partidos-admin.html',
})
export class PartidosAdmin implements OnInit {
  private readonly admin = inject(Administracion);

  protected readonly pendientes = signal<Partido[]>([]);
  protected readonly partido = signal<Partido | null>(null);
  protected readonly local = signal<Jugador[]>([]);
  protected readonly visitante = signal<Jugador[]>([]);
  protected readonly aviso = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.cargarPendientes();
  }

  protected generar(): void {
    this.admin.generarCalendario().subscribe({
      next: (c) => {
        this.avisar(`Calendario generado: ${c.jornadas} jornadas, ${c.partidos} partidos.`);
        this.cargarPendientes();
      },
      error: (err: HttpErrorResponse) => this.fallar(err),
    });
  }

  protected elegir(id: string): void {
    const p = this.pendientes().find((x) => x.id === Number(id)) ?? null;
    this.partido.set(p);
    if (p) {
      this.admin.plantilla(p.localId).subscribe((j) => this.local.set(j));
      this.admin.plantilla(p.visitanteId).subscribe((j) => this.visitante.set(j));
    }
  }

  protected programar(evento: Event, fechaHora: string, escenario: string): void {
    evento.preventDefault();
    const p = this.partido()!;
    this.admin.programar(p.id, fechaHora, escenario).subscribe({
      next: (r) => this.avisar(`Partido ${r.local} vs ${r.visitante} programado.`),
      error: (err: HttpErrorResponse) => this.fallar(err),
    });
  }

  /** Cada campo «goles» de un jugador repite su id en la lista de anotadores; el backend valida que cuadre. */
  protected registrar(evento: Event): void {
    evento.preventDefault();
    const datos = new FormData(evento.target as HTMLFormElement);
    const anotadores = [...this.local(), ...this.visitante()].flatMap((j) =>
      Array(Number(datos.get(`gol-${j.id}`) || 0)).fill(j.id),
    );
    const p = this.partido()!;
    this.admin
      .registrarResultado(p.id, Number(datos.get('golesLocal')), Number(datos.get('golesVisitante')), anotadores)
      .subscribe({
        next: (r) => {
          this.avisar(`Resultado registrado: ${r.local} ${r.golesLocal} - ${r.golesVisitante} ${r.visitante}.`);
          this.partido.set(null);
          this.cargarPendientes();
        },
        error: (err: HttpErrorResponse) => this.fallar(err),
      });
  }

  private cargarPendientes(): void {
    this.admin.partidosSinResultado().subscribe((p) => this.pendientes.set(p));
  }

  private avisar(texto: string): void {
    this.error.set(null);
    this.aviso.set(texto);
  }

  private fallar(err: HttpErrorResponse): void {
    this.aviso.set(null);
    this.error.set(mensajeDeError(err));
  }
}
