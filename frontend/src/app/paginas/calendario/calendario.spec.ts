import { ComponentFixture, TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { Calendario } from './calendario';
import { Pagina, Partido, Partidos } from '../../core/servicios/partidos';

describe('Calendario', () => {
  let fixture: ComponentFixture<Calendario>;
  const partidos = {
    resultado: signal<Pagina<Partido> | null>(null),
    equipos: signal([{ id: 4, nombre: 'Real Univalle' }]),
    cargar: vi.fn(),
    cargarEquipos: vi.fn(),
    filtrar: vi.fn(),
    irA: vi.fn(),
  };

  beforeEach(async () => {
    partidos.resultado.set({
      content: [
        { id: 1, jornada: 1, localId: 4, local: 'Real Univalle', visitanteId: 5, visitante: 'Visca Barça',
          fechaHora: null, escenario: null, estado: 'FINALIZADO', golesLocal: 2, golesVisitante: 1 },
      ],
      totalElements: 7, totalPages: 1, number: 0, size: 10,
    });
    await TestBed.configureTestingModule({
      imports: [Calendario],
      providers: [{ provide: Partidos, useValue: partidos }],
    }).compileComponents();
    fixture = TestBed.createComponent(Calendario);
    await fixture.whenStable();
  });

  it('al abrir carga el calendario y los equipos del filtro', () => {
    expect(partidos.cargar).toHaveBeenCalled();
    expect(partidos.cargarEquipos).toHaveBeenCalled();
  });

  it('muestra cada partido con su marcador', () => {
    const fila = (fixture.nativeElement as HTMLElement).querySelector('tbody tr')?.textContent;
    expect(fila).toContain('Real Univalle');
    expect(fila).toContain('2 - 1');
    expect(fila).toContain('Por programar');
  });

  it('elegir un equipo filtra por su id', () => {
    const select = (fixture.nativeElement as HTMLElement).querySelectorAll('select')[0];
    select.value = '4';
    select.dispatchEvent(new Event('change'));
    expect(partidos.filtrar).toHaveBeenCalledWith({ equipoId: 4 });
  });
});
