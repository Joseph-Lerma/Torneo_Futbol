import { ComponentFixture, TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { REFRESCO_MS, Tablas } from './tablas';
import { Estadisticas, FilaTabla, Goleador } from '../../core/servicios/estadisticas';

describe('Tablas', () => {
  let fixture: ComponentFixture<Tablas>;
  const estadisticas = {
    posiciones: signal<FilaTabla[]>([]),
    goleadores: signal<Goleador[]>([]),
    refrescar: vi.fn(),
  };

  beforeEach(async () => {
    vi.useFakeTimers();
    estadisticas.refrescar.mockClear();
    await TestBed.configureTestingModule({
      imports: [Tablas],
      providers: [{ provide: Estadisticas, useValue: estadisticas }],
    }).compileComponents();
    fixture = TestBed.createComponent(Tablas);
    fixture.detectChanges();
  });

  afterEach(() => vi.useRealTimers());

  it('se vuelve a pedir sola, sin recargar la página', () => {
    expect(estadisticas.refrescar).toHaveBeenCalledTimes(1);
    vi.advanceTimersByTime(REFRESCO_MS * 2);
    expect(estadisticas.refrescar).toHaveBeenCalledTimes(3);
    fixture.destroy();
    vi.advanceTimersByTime(REFRESCO_MS);
    expect(estadisticas.refrescar).toHaveBeenCalledTimes(3);
  });

  it('cuando llegan puntos nuevos la tabla los muestra', () => {
    estadisticas.posiciones.set([
      { posicion: 1, equipoId: 4, equipo: 'Real Univalle', jugados: 1, ganados: 1, empatados: 0, perdidos: 0,
        golesAFavor: 2, golesEnContra: 1, diferenciaGoles: 1, puntos: 3 },
    ]);
    estadisticas.goleadores.set([{ posicion: 1, jugadorId: 9, nombre: 'Ana', numero: 9, equipo: 'Real Univalle', goles: 2 }]);
    fixture.detectChanges();
    const html = fixture.nativeElement as HTMLElement;
    expect(html.querySelector('.posiciones .puntos')?.textContent).toBe('3');
    expect(html.querySelector('.goleadores tbody')?.textContent).toContain('Ana');
  });

  it('pide el escudo de cada equipo a torneo-service', () => {
    estadisticas.posiciones.set([
      { posicion: 1, equipoId: 4, equipo: 'Real Univalle', jugados: 0, ganados: 0, empatados: 0, perdidos: 0,
        golesAFavor: 0, golesEnContra: 0, diferenciaGoles: 0, puntos: 0 },
    ]);
    fixture.detectChanges();
    const img = (fixture.nativeElement as HTMLElement).querySelector<HTMLImageElement>('.posiciones .escudo img');
    expect(img?.getAttribute('src')).toContain('/equipos/4/escudo');
  });
});
