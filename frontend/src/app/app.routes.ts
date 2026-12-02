import { Routes } from '@angular/router';
import { Calendario } from './paginas/calendario/calendario';
import { Tablas } from './paginas/tablas/tablas';

export const routes: Routes = [
  { path: 'calendario', component: Calendario },
  { path: 'tablas', component: Tablas },
  { path: '', redirectTo: 'tablas', pathMatch: 'full' },
];
