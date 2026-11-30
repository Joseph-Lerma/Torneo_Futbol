import { Component, inject } from '@angular/core';
import { Torneo } from '../../core/servicios/torneo';

@Component({
  imports: [],
  selector: 'app-tablas',
  styleUrl: './tablas.css',
  templateUrl: './tablas.html',
})
export class Tablas {
  torneo = inject(Torneo);
}
