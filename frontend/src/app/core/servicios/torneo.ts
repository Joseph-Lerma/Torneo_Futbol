import { Service, signal, computed } from '@angular/core';

@Service()
export class Torneo {
  equipos = signal<string[]>([]);
  totalEquipos = computed(() => this.equipos().length);

  agregarEquipo(nombre: string) {
    this.equipos.update((lista) => [...lista, nombre]);
  }
}
