import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { environment } from '../../environments/environment';
import { Auth } from './servicios/auth';

const API = [environment.apiTorneo, environment.apiEstadisticas];

/** Adjunta el token de Keycloak solo a las peticiones hacia los dos servicios del torneo. */
export const tokenInterceptor: HttpInterceptorFn = (req, next) => {
  if (!API.some((base) => req.url.startsWith(base))) {
    return next(req);
  }
  return from(inject(Auth).token()).pipe(
    switchMap((token) =>
      next(token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req),
    ),
  );
};
