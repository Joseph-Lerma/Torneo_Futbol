import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { Observable, map, of, switchMap } from 'rxjs';
import { Administracion, mensajeDeError } from '../../core/servicios/administracion';
import { Auth } from '../../core/servicios/auth';
import { Partidos } from '../../core/servicios/partidos';

/** HU-16 / SCRUM-106: inscribir equipos con escudo (organizador) y jugadores con foto (delegado en su equipo). */
@Component({
  selector: 'app-inscripcion',
  styleUrl: './inscripcion.css',
  templateUrl: './inscripcion.html',
})
export class Inscripcion implements OnInit {
  protected readonly auth = inject(Auth);
  protected readonly partidos = inject(Partidos);
  private readonly admin = inject(Administracion);

  /** El organizador elige cualquier equipo; el delegado solo ve el suyo. */
  protected readonly equiposDisponibles = computed(() =>
    this.auth.esOrganizador()
      ? this.partidos.equipos()
      : this.partidos.equipos().filter((e) => e.id === this.auth.equipoId()),
  );

  protected readonly aviso = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.partidos.cargarEquipos();
  }

  protected inscribirEquipo(evento: Event, nombre: string, delegado: string, escudo?: File): void {
    evento.preventDefault();
    this.admin
      .crearEquipo(nombre, delegado)
      .pipe(switchMap((e) => this.conArchivo(e, escudo, (id, a) => this.admin.subirEscudo(id, a))))
      .subscribe({
        next: (e) => {
          this.avisar(`Equipo ${e.nombre} inscrito.`);
          this.partidos.cargarEquipos();
        },
        error: (err: HttpErrorResponse) => this.fallar(err),
      });
  }

  /** El delegado siempre inscribe en el equipo de su token; el organizador elige el equipo. */
  protected inscribirJugador(evento: Event, equipo: string, nombre: string, documento: string, numero: string, foto?: File): void {
    evento.preventDefault();
    const equipoId = this.auth.esOrganizador() ? Number(equipo) : this.auth.equipoId()!;
    this.admin
      .inscribirJugador(equipoId, nombre, documento, Number(numero))
      .pipe(switchMap((j) => this.conArchivo(j, foto, (id, a) => this.admin.subirFoto(id, a))))
      .subscribe({
        next: (j) => this.avisar(`Jugador ${j.nombre} (${j.numero}) inscrito.`),
        error: (err: HttpErrorResponse) => this.fallar(err),
      });
  }

  /** Sube la imagen si se eligió una y devuelve lo que se acaba de crear. */
  private conArchivo<T extends { id: number }>(
    creado: T,
    archivo: File | undefined,
    subir: (id: number, archivo: File) => Observable<unknown>,
  ): Observable<T> {
    return archivo ? subir(creado.id, archivo).pipe(map(() => creado)) : of(creado);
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
