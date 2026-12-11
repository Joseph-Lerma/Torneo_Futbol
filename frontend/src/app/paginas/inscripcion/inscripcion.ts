import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, WritableSignal, computed, inject, signal } from '@angular/core';
import { Observable, map, of, switchMap } from 'rxjs';
import { Administracion, mensajeDeError } from '../../core/servicios/administracion';
import { Auth } from '../../core/servicios/auth';
import { Partidos } from '../../core/servicios/partidos';
import { urlEscudo } from '../../core/imagenes';
import { FichaEquipo } from './ficha-equipo';

interface Credencial {
  equipo: string;
  usuario: string;
  correo: string;
  contrasena: string;
}

/** HU-16 / SCRUM-106: inscribir equipos con escudo (organizador) y jugadores con foto (delegado en su equipo). */
@Component({
  selector: 'app-inscripcion',
  imports: [FichaEquipo],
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
  /** Datos de la cuenta recién creada para entregar al delegado; la contraseña no se vuelve a mostrar. */
  protected readonly credencial = signal<Credencial | null>(null);
  protected readonly error = signal<string | null>(null);

  /** Pestaña visible y vista previa de las imágenes elegidas; solo estado de la pantalla. */
  protected readonly pestana = signal<'equipos' | 'jugadores'>('jugadores');
  protected readonly vistaEscudo = signal<string | null>(null);
  protected readonly vistaFoto = signal<string | null>(null);

  /** Equipos que el backend da por habilitados (RF-03) y equipo cuya ficha se muestra. */
  protected readonly habilitados = signal<ReadonlySet<number>>(new Set());
  private readonly elegido = signal<number | null>(null);
  protected readonly equipoFicha = computed(() =>
    this.auth.esOrganizador() ? (this.elegido() ?? this.partidos.equipos()[0]?.id ?? null) : this.auth.equipoId(),
  );
  /** Sube con cada inscripción para que la ficha se vuelva a pedir. */
  protected readonly version = signal(0);
  protected readonly urlEscudo = urlEscudo;

  ngOnInit(): void {
    this.partidos.cargarEquipos();
    this.cargarHabilitados();
    if (this.auth.esOrganizador()) {
      this.pestana.set('equipos');
    }
  }

  protected verEquipo(id: number): void {
    this.elegido.set(id);
    this.pestana.set('jugadores');
  }

  protected elegirEquipo(valor: string): void {
    this.elegido.set(Number(valor));
  }

  protected previsualizar(input: HTMLInputElement, vista: WritableSignal<string | null>): void {
    const archivo = input.files?.[0];
    const anterior = vista();
    if (anterior) {
      URL.revokeObjectURL(anterior);
    }
    vista.set(archivo ? URL.createObjectURL(archivo) : null);
  }

  protected inscribirEquipo(evento: Event, nombre: string, delegado: string, correo: string, escudo?: File): void {
    evento.preventDefault();
    this.admin
      .crearEquipo(nombre, delegado, correo)
      .pipe(switchMap((e) => this.conArchivo(e, escudo, (id, a) => this.admin.subirEscudo(id, a))))
      .subscribe({
        next: (e) => {
          if (e.contrasenaTemporal) {
            this.avisar(`Equipo ${e.nombre} inscrito y cuenta de ${e.delegado} creada en Keycloak.`);
            this.credencial.set({
              equipo: e.nombre,
              usuario: e.delegado,
              correo: e.correoDelegado ?? correo,
              contrasena: e.contrasenaTemporal,
            });
          } else {
            this.avisar(`Equipo ${e.nombre} inscrito.`);
          }
          this.limpiar(evento, this.vistaEscudo);
          this.partidos.cargarEquipos();
          this.actualizar();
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
        next: (j) => {
          this.avisar(`Jugador ${j.nombre} (${j.numero}) inscrito.`);
          this.limpiar(evento, this.vistaFoto);
          this.elegido.set(equipoId);
          this.actualizar();
        },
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

  private cargarHabilitados(): void {
    this.admin.habilitados().subscribe((lista) => this.habilitados.set(new Set(lista.map((e) => e.id))));
  }

  private actualizar(): void {
    this.cargarHabilitados();
    this.version.update((v) => v + 1);
  }

  private limpiar(evento: Event, vista: WritableSignal<string | null>): void {
    (evento.target as HTMLFormElement).reset();
    vista.set(null);
  }

  private avisar(texto: string): void {
    this.error.set(null);
    this.aviso.set(texto);
  }

  private fallar(err: HttpErrorResponse): void {
    this.aviso.set(null);
    this.credencial.set(null);
    this.error.set(mensajeDeError(err));
  }
}
