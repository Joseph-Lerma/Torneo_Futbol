import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { Estadisticas } from '../../core/servicios/estadisticas';
import { urlEscudo } from '../../core/imagenes';

/** Cada cuánto se vuelve a pedir la tabla: con la meta de 5 s del RF-07, el cambio se ve sin recargar. */
export const REFRESCO_MS = 3000;

/** HU-15: tabla de posiciones y goleadores, actualizadas solas. */
@Component({
  selector: 'app-tablas',
  styleUrl: './tablas.css',
  templateUrl: './tablas.html',
})
export class Tablas implements OnInit {
  protected readonly estadisticas = inject(Estadisticas);
  protected readonly urlEscudo = urlEscudo;
  private readonly destroyRef = inject(DestroyRef);

  ngOnInit(): void {
    this.estadisticas.refrescar();
    const reloj = setInterval(() => this.estadisticas.refrescar(), REFRESCO_MS);
    this.destroyRef.onDestroy(() => clearInterval(reloj));
  }
}
