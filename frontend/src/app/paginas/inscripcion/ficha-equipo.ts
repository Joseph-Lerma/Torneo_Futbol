import { Component, effect, inject, input, signal } from '@angular/core';
import { Administracion, EquipoDetalle, Jugador } from '../../core/servicios/administracion';
import { urlEscudo, urlFoto } from '../../core/imagenes';

/** SCRUM-137: escudo, estado, posición y plantilla con fotos de un equipo, tal como los entrega el backend. */
@Component({
  selector: 'app-ficha-equipo',
  styleUrl: './ficha-equipo.css',
  templateUrl: './ficha-equipo.html',
})
export class FichaEquipo {
  private readonly admin = inject(Administracion);

  readonly equipoId = input.required<number>();
  readonly habilitado = input(false);
  /** Sube cada vez que se inscribe algo, para volver a pedir la ficha. */
  readonly version = input(0);

  protected readonly equipo = signal<EquipoDetalle | null>(null);
  protected readonly jugadores = signal<Jugador[]>([]);
  protected readonly urlEscudo = urlEscudo;
  protected readonly urlFoto = urlFoto;

  constructor() {
    effect(() => {
      const id = this.equipoId();
      this.version();
      this.admin.equipo(id).subscribe((e) => this.equipo.set(e));
      this.admin.plantilla(id).subscribe((j) => this.jugadores.set(j));
    });
  }
}
