import { TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { provideRouter } from '@angular/router';
import { App } from './app';
import { Auth } from './core/servicios/auth';

const auth = {
  autenticado: signal(false),
  usuario: signal<string | null>(null),
  esOrganizador: signal(false),
  esDelegado: signal(false),
  login: vi.fn(),
  logout: vi.fn(),
};

describe('App', () => {
  beforeEach(async () => {
    auth.autenticado.set(false);
    auth.usuario.set(null);
    auth.esOrganizador.set(false);
    auth.esDelegado.set(false);
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), { provide: Auth, useValue: auth }],
    }).compileComponents();
  });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(App);
    const app = fixture.componentInstance;
    expect(app).toBeTruthy();
  });

  it('should render navigation links', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;
    const nav = compiled.querySelector('nav')?.textContent;
    expect(nav).toContain('Tablas');
    expect(nav).toContain('Calendario');
  });

  it('sin sesión ofrece iniciar sesión', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const boton = (fixture.nativeElement as HTMLElement).querySelector('.sesion button') as HTMLButtonElement;
    expect(boton.textContent).toContain('Iniciar sesión');
    boton.click();
    expect(auth.login).toHaveBeenCalled();
  });

  it('con sesión muestra el usuario y el botón de salir', async () => {
    auth.autenticado.set(true);
    auth.usuario.set('organizador');
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const sesion = (fixture.nativeElement as HTMLElement).querySelector('.sesion')?.textContent;
    expect(sesion).toContain('organizador');
    expect(sesion).toContain('Salir');
  });

  it('el enlace de administración solo aparece para organizador o delegado', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    expect((fixture.nativeElement as HTMLElement).querySelector('a.admin')).toBeNull();
    auth.esDelegado.set(true);
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).querySelector('a.admin')).not.toBeNull();
  });
});
