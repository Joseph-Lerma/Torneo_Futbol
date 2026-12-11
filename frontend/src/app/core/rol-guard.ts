import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Auth } from './servicios/auth';

/**
 * Deja entrar solo a quien tiene alguno de los roles. Es comodidad de la interfaz:
 * la autorización de verdad la hace cada servicio con el token.
 */
export const rolGuard =
  (...roles: string[]): CanActivateFn =>
  () => {
    const auth = inject(Auth);
    if (!auth.autenticado()) {
      auth.login();
      return false;
    }
    return roles.some((r) => auth.roles().includes(r)) || inject(Router).parseUrl('/');
  };
