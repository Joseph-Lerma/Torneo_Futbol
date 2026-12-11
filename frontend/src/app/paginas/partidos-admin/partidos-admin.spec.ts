import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { PartidosAdmin } from './partidos-admin';
import { Administracion } from '../../core/servicios/administracion';

describe('PartidosAdmin', () => {
  let fixture: ComponentFixture<PartidosAdmin>;
  const partido = { id: 7, jornada: 1, localId: 1, local: 'A', visitanteId: 2, visitante: 'B',
    fechaHora: null, escenario: null, estado: 'PROGRAMADO', golesLocal: null, golesVisitante: null };
  const admin = {
    partidosSinResultado: vi.fn(() => of([partido])),
    partidosFinalizados: vi.fn(() => of([{ ...partido, id: 8, estado: 'FINALIZADO', golesLocal: 2, golesVisitante: 0 }])),
    corregirResultado: vi.fn(),
    generarCalendario: vi.fn(),
    plantilla: vi.fn((equipo: number) => of(equipo === 1
      ? [{ id: 11, nombre: 'Ana', numero: 9 }, { id: 12, nombre: 'Bea', numero: 7 }]
      : [{ id: 21, nombre: 'Caro', numero: 10 }])),
    programar: vi.fn(),
    registrarResultado: vi.fn(),
  };
  const html = () => fixture.nativeElement as HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PartidosAdmin],
      providers: [{ provide: Administracion, useValue: admin }],
    }).compileComponents();
    fixture = TestBed.createComponent(PartidosAdmin);
    await fixture.whenStable();
  });

  function elegirPartido() {
    const select = html().querySelector('select')!;
    select.value = '7';
    select.dispatchEvent(new Event('change'));
    fixture.detectChanges();
  }

  it('generar el calendario muestra cuántos partidos se crearon', () => {
    admin.generarCalendario.mockReturnValue(of({ jornadas: 7, partidos: 28 }));
    html().querySelector<HTMLButtonElement>('button.generar')!.click();
    fixture.detectChanges();
    expect(html().querySelector('.aviso')?.textContent).toContain('28 partidos');
  });

  it('el resultado envía un anotador por cada gol de cada jugador', () => {
    elegirPartido();
    const valor = (nombre: string, v: string) =>
      (html().querySelector<HTMLInputElement>(`[name="${nombre}"]`)!.value = v);
    valor('golesLocal', '3');
    valor('golesVisitante', '1');
    valor('gol-11', '2');
    valor('gol-12', '1');
    valor('gol-21', '1');
    admin.registrarResultado.mockReturnValue(of({ ...partido, golesLocal: 3, golesVisitante: 1 }));
    html().querySelector<HTMLFormElement>('form.resultado')!.dispatchEvent(new Event('submit'));
    expect(admin.registrarResultado).toHaveBeenCalledWith(7, 3, 1, [11, 11, 12, 21]);
  });

  it('corregir un partido jugado parte de su marcador y envía la corrección', () => {
    const select = html().querySelectorAll('select')[1];
    select.value = '8';
    select.dispatchEvent(new Event('change'));
    fixture.detectChanges();
    expect(html().querySelector('form.programar')).toBeNull();
    const campo = (nombre: string) => html().querySelector<HTMLInputElement>(`[name="${nombre}"]`)!;
    expect(campo('golesLocal').value).toBe('2');
    campo('golesLocal').value = '1';
    campo('golesVisitante').value = '1';
    campo('gol-11').value = '1';
    campo('gol-21').value = '1';
    admin.corregirResultado.mockReturnValue(of({ ...partido, id: 8, golesLocal: 1, golesVisitante: 1 }));
    html().querySelector<HTMLFormElement>('form.resultado')!.dispatchEvent(new Event('submit'));
    fixture.detectChanges();
    expect(admin.corregirResultado).toHaveBeenCalledWith(8, 1, 1, [11, 21]);
    expect(admin.registrarResultado).not.toHaveBeenCalledWith(8, expect.anything(), expect.anything(), expect.anything());
    expect(html().querySelector('.aviso')?.textContent).toContain('corregido');
  });

  it('si el backend rechaza la programación se ve su mensaje', () => {
    elegirPartido();
    admin.programar.mockReturnValue(throwError(() => new HttpErrorResponse({
      status: 409, error: { mensaje: 'No se puede reprogramar un partido que ya tiene resultado' } })));
    html().querySelector<HTMLFormElement>('form.programar')!.dispatchEvent(new Event('submit'));
    fixture.detectChanges();
    expect(html().querySelector('.error')?.textContent).toContain('ya tiene resultado');
  });
});
