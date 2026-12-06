import { Routes } from '@angular/router';
import { Calendario } from './paginas/calendario/calendario';
import { Tablas } from './paginas/tablas/tablas';
import { Inscripcion } from './paginas/inscripcion/inscripcion';
import { rolGuard } from './core/rol-guard';

export const routes: Routes = [
  { path: 'calendario', component: Calendario },
  { path: 'tablas', component: Tablas },
  { path: 'admin/inscripcion', component: Inscripcion, canActivate: [rolGuard('organizador', 'delegado')] },
  { path: '', redirectTo: 'tablas', pathMatch: 'full' },
];
