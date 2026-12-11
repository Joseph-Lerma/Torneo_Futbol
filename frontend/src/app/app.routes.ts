import { Routes } from '@angular/router';
import { Calendario } from './paginas/calendario/calendario';
import { Tablas } from './paginas/tablas/tablas';
import { Inscripcion } from './paginas/inscripcion/inscripcion';
import { PartidosAdmin } from './paginas/partidos-admin/partidos-admin';
import { rolGuard } from './core/rol-guard';

export const routes: Routes = [
  { path: 'calendario', component: Calendario },
  { path: 'tablas', component: Tablas },
  { path: 'admin/inscripcion', component: Inscripcion, canActivate: [rolGuard('organizador', 'delegado')] },
  { path: 'admin/partidos', component: PartidosAdmin, canActivate: [rolGuard('organizador')] },
  { path: '', redirectTo: 'tablas', pathMatch: 'full' },
];
