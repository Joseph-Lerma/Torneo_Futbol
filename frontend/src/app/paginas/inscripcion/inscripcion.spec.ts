import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { computed, signal } from '@angular/core';
import { of, throwError } from 'rxjs';
import { Inscripcion } from './inscripcion';
import { Administracion } from '../../core/servicios/administracion';
import { Auth } from '../../core/servicios/auth';
import { Partidos } from '../../core/servicios/partidos';

describe('Inscripcion', () => {
  let fixture: ComponentFixture<Inscripcion>;
  const roles = signal<string[]>(['organizador']);
  const auth = { roles, esOrganizador: computed(() => roles().includes('organizador')), equipoId: signal<number | null>(3) };
  const partidos = { equipos: signal([{ id: 3, nombre: 'Real Univalle' }]), cargarEquipos: vi.fn() };
  const admin = {
    crearEquipo: vi.fn(), subirEscudo: vi.fn(), inscribirJugador: vi.fn(), subirFoto: vi.fn(),
    habilitados: vi.fn(() => of([{ id: 3, nombre: 'Real Univalle' }])),
    equipo: vi.fn(() => of({ id: 3, nombre: 'Real Univalle', delegado: 'delegado', tieneEscudo: false, posicion: 2, puntos: 7 })),
    plantilla: vi.fn(() => of([{ id: 5, nombre: 'Ana', documento: 'CC-1', numero: 9, equipoId: 3, tieneFoto: true }])),
  };

  async function crear(conRoles: string[]) {
    roles.set(conRoles);
    await TestBed.configureTestingModule({
      imports: [Inscripcion],
      providers: [
        { provide: Auth, useValue: auth },
        { provide: Partidos, useValue: partidos },
        { provide: Administracion, useValue: admin },
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(Inscripcion);
    await fixture.whenStable();
  }

  const html = () => fixture.nativeElement as HTMLElement;

  function enviar(selector: string, valores: string[]) {
    html().querySelectorAll<HTMLInputElement>(`${selector} input:not([type=file]):not([type=hidden])`)
      .forEach((input, i) => (input.value = valores[i]));
    html().querySelector<HTMLFormElement>(selector)!.dispatchEvent(new Event('submit'));
    fixture.detectChanges();
  }

  it('el organizador inscribe un equipo y ve la confirmación', async () => {
    await crear(['organizador']);
    admin.crearEquipo.mockReturnValue(of({ id: 9, nombre: 'Visca Barça', delegado: 'ana', correoDelegado: null, contrasenaTemporal: null }));
    enviar('form.equipo', ['Visca Barça', 'ana', 'ana@correo.co']);
    expect(admin.crearEquipo).toHaveBeenCalledWith('Visca Barça', 'ana', 'ana@correo.co');
    expect(html().querySelector('.aviso')?.textContent).toContain('Visca Barça');
    expect(html().querySelector('.credencial')).toBeNull();
  });

  it('muestra una vez la contraseña temporal de la cuenta del delegado', async () => {
    await crear(['organizador']);
    admin.crearEquipo.mockReturnValue(of({
      id: 9, nombre: 'Visca Barça', delegado: 'ana', correoDelegado: 'ana@correo.co', contrasenaTemporal: 'Temporal2345' }));
    enviar('form.equipo', ['Visca Barça', 'Ana', 'ana@correo.co']);
    const credencial = html().querySelector('.credencial')!;
    expect(credencial.textContent).toContain('ana@correo.co');
    expect(credencial.querySelector('code')?.textContent).toContain('Temporal2345');
    credencial.querySelector<HTMLButtonElement>('button')!.click();
    fixture.detectChanges();
    expect(html().querySelector('.credencial')).toBeNull();
  });

  it('el delegado no ve el formulario de equipo e inscribe en su equipo', async () => {
    await crear(['delegado']);
    expect(html().querySelector('form.equipo')).toBeNull();
    admin.inscribirJugador.mockReturnValue(of({ id: 1, nombre: 'Ana', numero: 9 }));
    enviar('form.jugador', ['Ana', 'CC-1', '9']);
    expect(admin.inscribirJugador).toHaveBeenCalledWith(3, 'Ana', 'CC-1', 9);
  });

  it('marca los equipos que el backend da por habilitados', async () => {
    await crear(['organizador']);
    expect(html().querySelector('.lista li')?.textContent).toContain('Habilitado');
  });

  it('muestra la ficha del equipo con su plantilla, fotos y puntos', async () => {
    await crear(['delegado']);
    const ficha = html().querySelector('app-ficha-equipo')!;
    expect(admin.equipo).toHaveBeenCalledWith(3);
    expect(ficha.textContent).toContain('Ana');
    expect(ficha.textContent).toContain('7');
    expect(ficha.querySelector('.foto img')?.getAttribute('src')).toContain('/jugadores/5/foto');
  });

  it('muestra el error que devuelve el backend', async () => {
    await crear(['organizador']);
    admin.inscribirJugador.mockReturnValue(throwError(() => new HttpErrorResponse({
      status: 409, error: { mensaje: 'El número 9 ya está en uso en este equipo' } })));
    enviar('form.jugador', ['Ana', 'CC-1', '9']);
    expect(html().querySelector('.error')?.textContent).toContain('El número 9 ya está en uso');
  });
});
