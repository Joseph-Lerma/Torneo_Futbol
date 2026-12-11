import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../environments/environment';
import { Estadisticas } from './estadisticas';

describe('Estadisticas', () => {
  it('refrescar trae la tabla y los goleadores', () => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const estadisticas = TestBed.inject(Estadisticas);
    const backend = TestBed.inject(HttpTestingController);

    estadisticas.refrescar();
    backend.expectOne(`${environment.apiEstadisticas}/tabla`).flush([{ equipo: 'A', puntos: 3 }]);
    backend.expectOne(`${environment.apiEstadisticas}/goleadores`).flush([{ nombre: 'Ana', goles: 2 }]);

    expect(estadisticas.posiciones()[0].puntos).toBe(3);
    expect(estadisticas.goleadores()[0].nombre).toBe('Ana');
    backend.verify();
  });
});
