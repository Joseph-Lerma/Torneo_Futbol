import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../environments/environment';
import { Partidos } from './partidos';

describe('Partidos', () => {
  let partidos: Partidos;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    partidos = TestBed.inject(Partidos);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  it('pide solo los filtros que tienen valor y vuelve a la primera página', () => {
    partidos.pagina.set(3);
    partidos.filtrar({ equipoId: 4, estado: 'FINALIZADO' });

    const req = backend.expectOne((r) => r.url === `${environment.apiTorneo}/partidos`);
    expect(req.request.params.get('equipoId')).toBe('4');
    expect(req.request.params.get('estado')).toBe('FINALIZADO');
    expect(req.request.params.has('jornada')).toBe(false);
    expect(req.request.params.get('page')).toBe('0');
    req.flush({ content: [], totalElements: 0, totalPages: 0, number: 0, size: 10 });
    expect(partidos.resultado()?.totalElements).toBe(0);
  });

  it('irA cambia de página conservando los filtros', () => {
    partidos.filtros.set({ jornada: 2, equipoId: null, estado: null });
    partidos.irA(1);

    const req = backend.expectOne((r) => r.url === `${environment.apiTorneo}/partidos`);
    expect(req.request.params.get('page')).toBe('1');
    expect(req.request.params.get('jornada')).toBe('2');
    req.flush({ content: [], totalElements: 0, totalPages: 0, number: 1, size: 10 });
  });
});
