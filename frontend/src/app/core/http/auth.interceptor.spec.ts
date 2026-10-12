import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { authInterceptor } from './auth.interceptor';
import { AuthStore } from '../auth/auth.store';

describe('authInterceptor', () => {
  let http: HttpClient;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  it('no añade cabecera si no hay sesión', () => {
    http.get('/api/v1/garments').subscribe();
    const req = backend.expectOne('/api/v1/garments');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush({});
  });

  it('añade el Bearer token tras iniciar sesión', async () => {
    const store = TestBed.inject(AuthStore);
    const login = store.login('demo@outfitario.test', 'x');
    // JWT de prueba con el claim roles (cabecera.payload.firma)
    const payload = btoa(JSON.stringify({ sub: 'u1', roles: ['ROLE_USER'] }));
    backend.expectOne('/api/v1/auth/login').flush({ accessToken: `h.${payload}.s`, tokenType: 'Bearer', expiresIn: 900 });
    await login;

    http.get('/api/v1/garments').subscribe();
    const req = backend.expectOne('/api/v1/garments');
    expect(req.request.headers.get('Authorization')).toBe(`Bearer h.${payload}.s`);
    req.flush({});
  });
});
