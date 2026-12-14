import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { vi } from 'vitest';
import { TryOnJob, TryOnRequest } from '../api/tryon.api';
import { TryOnJobs } from './tryon-jobs';

const REQUEST: TryOnRequest = { modelId: 'lucia', garmentIds: ['g1', 'g2'], seed: 42 };

function job(changes: Partial<TryOnJob>): TryOnJob {
  return {
    id: 'j1', status: 'QUEUED', queuePosition: 0, garment: 0, garments: 2, step: 0, steps: 0,
    elapsedSeconds: 0, resultUrl: null, messageKey: null, ...changes,
  };
}

describe('TryOnJobs', () => {
  let jobs: TryOnJobs;
  let backend: HttpTestingController;

  beforeEach(() => {
    vi.useFakeTimers();
    sessionStorage.clear();
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    jobs = TestBed.inject(TryOnJobs);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    backend.verify();
    vi.useRealTimers();
  });

  /** Deja que terminen las promesas pendientes (las respuestas HTTP se resuelven en microtareas). */
  const settle = () => vi.advanceTimersByTimeAsync(0);

  it('pide la prueba y sigue consultando su estado hasta que está lista', async () => {
    const started = jobs.start(REQUEST);
    backend.expectOne({ method: 'POST', url: '/api/v1/tryon' }).flush(job({}));
    await started;
    expect(jobs.running()).toBe(true);

    await vi.advanceTimersByTimeAsync(1500);
    backend.expectOne('/api/v1/tryon/jobs/j1').flush(job({ status: 'RUNNING', garment: 2, step: 10, steps: 20 }));
    await settle();
    // prenda 1 terminada + media prenda 2, de 2 prendas
    expect(jobs.progress()).toBeCloseTo(0.75);

    await vi.advanceTimersByTimeAsync(1500);
    backend.expectOne('/api/v1/tryon/jobs/j1').flush(job({ status: 'DONE', resultUrl: '/api/v1/media?key=x' }));
    await settle();
    expect(jobs.running()).toBe(false);
    expect(jobs.progress()).toBe(1);

    await vi.advanceTimersByTimeAsync(5000);
    backend.expectNone('/api/v1/tryon/jobs/j1');   // terminada: ya no se consulta más
  });

  it('recuerda la prueba en marcha al recargar la página', async () => {
    const started = jobs.start(REQUEST);
    backend.expectOne('/api/v1/tryon').flush(job({ status: 'RUNNING', garment: 1 }));
    await started;

    // Otra instancia (como tras recargar) retoma la misma prueba
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const reloaded = TestBed.inject(TryOnJobs);
    const http = TestBed.inject(HttpTestingController);
    http.expectOne('/api/v1/tryon/jobs/j1').flush(job({ status: 'DONE', resultUrl: '/r' }));
    await settle();
    expect(reloaded.request()).toEqual(REQUEST);
    expect(reloaded.job()?.status).toBe('DONE');
    backend = http;
  });

  it('si el servidor ya no conoce la prueba, la olvida', async () => {
    const started = jobs.start(REQUEST);
    backend.expectOne('/api/v1/tryon').flush(job({}));
    await started;

    await vi.advanceTimersByTimeAsync(1500);
    backend.expectOne('/api/v1/tryon/jobs/j1').flush(null, { status: 404, statusText: 'Not Found' });
    await settle();
    expect(jobs.job()).toBeNull();
    expect(sessionStorage.getItem('outfitario.tryon')).toBeNull();
  });

  it('cancelar avisa al servidor y deja de consultar', async () => {
    const started = jobs.start(REQUEST);
    backend.expectOne('/api/v1/tryon').flush(job({ status: 'RUNNING' }));
    await started;

    const cancelled = jobs.cancel();
    backend.expectOne({ method: 'DELETE', url: '/api/v1/tryon/jobs/j1' }).flush(job({ status: 'CANCELLED' }));
    await cancelled;
    expect(jobs.running()).toBe(false);

    await vi.advanceTimersByTimeAsync(5000);
    backend.expectNone('/api/v1/tryon/jobs/j1');
  });
});
