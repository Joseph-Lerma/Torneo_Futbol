import { Component, OnInit, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { EstadoPartido, Partidos } from '../../core/servicios/partidos';

/** HU-15 / RF-10: calendario público, paginado y con filtros. */
@Component({
  imports: [DatePipe],
  selector: 'app-calendario',
  styleUrl: './calendario.css',
  templateUrl: './calendario.html',
})
export class Calendario implements OnInit {
  protected readonly partidos = inject(Partidos);

  ngOnInit(): void {
    this.partidos.cargarEquipos();
    this.partidos.cargar();
  }

  protected jornada(valor: string): void {
    this.partidos.filtrar({ jornada: valor ? Number(valor) : null });
  }

  protected equipo(valor: string): void {
    this.partidos.filtrar({ equipoId: valor ? Number(valor) : null });
  }

  protected estado(valor: string): void {
    this.partidos.filtrar({ estado: (valor || null) as EstadoPartido | null });
  }
}
