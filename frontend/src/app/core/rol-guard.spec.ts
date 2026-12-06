import { TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { Auth } from './servicios/auth';
import { rolGuard } from './rol-guard';

describe('rolGuard', () => {
  const auth = { autenticado: signal(false), roles: signal<string[]>([]), login: vi.fn() };
  const ejecutar = (...roles: string[]) =>
    TestBed.runInInjectionContext(() =>
      rolGuard(...roles)({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot),
    );

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideRouter([]), { provide: Auth, useValue: auth }] });
    auth.login.mockClear();
  });

  it('sin sesión manda a iniciar sesión', () => {
    auth.autenticado.set(false);
    expect(ejecutar('organizador')).toBe(false);
    expect(auth.login).toHaveBeenCalled();
  });

  it('con el rol pedido deja entrar', () => {
    auth.autenticado.set(true);
    auth.roles.set(['delegado']);
    expect(ejecutar('organizador', 'delegado')).toBe(true);
  });

  it('sin el rol pedido vuelve al inicio', () => {
    auth.autenticado.set(true);
    auth.roles.set(['delegado']);
    const resultado = ejecutar('organizador');
    expect(resultado instanceof UrlTree).toBe(true);
    expect(TestBed.inject(Router).serializeUrl(resultado as UrlTree)).toBe('/');
  });
});
