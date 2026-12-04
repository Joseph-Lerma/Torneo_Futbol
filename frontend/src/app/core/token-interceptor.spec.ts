import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../environments/environment';
import { Auth } from './servicios/auth';
import { tokenInterceptor } from './token-interceptor';

describe('tokenInterceptor', () => {
  const auth = { token: vi.fn<() => Promise<string | undefined>>() };
  let http: HttpClient;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([tokenInterceptor])),
        provideHttpClientTesting(),
        { provide: Auth, useValue: auth },
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  it('agrega el token a las peticiones hacia los servicios', async () => {
    auth.token.mockResolvedValue('abc');
    http.post(`${environment.apiTorneo}/equipos`, {}).subscribe();
    await Promise.resolve();
    const req = backend.expectOne(`${environment.apiTorneo}/equipos`);
    expect(req.request.headers.get('Authorization')).toBe('Bearer abc');
    req.flush({});
  });

  it('sin sesión deja la petición igual', async () => {
    auth.token.mockResolvedValue(undefined);
    http.get(`${environment.apiEstadisticas}/tabla`).subscribe();
    await Promise.resolve();
    const req = backend.expectOne(`${environment.apiEstadisticas}/tabla`);
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush([]);
  });

  it('no envía el token a otros sitios', () => {
    http.get('https://otro-sitio.com/datos').subscribe();
    const req = backend.expectOne('https://otro-sitio.com/datos');
    expect(req.request.headers.has('Authorization')).toBe(false);
    expect(auth.token).not.toHaveBeenCalled();
    req.flush({});
  });
});
