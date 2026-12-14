import { computed, inject, Injectable, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { TryOnApi, TryOnJob, TryOnRequest } from '../api/tryon.api';
import { messageKeyOf } from '../http/problem';

const STORAGE_KEY = 'outfitario.tryon';
const POLL_MS = 1500;

/**
 * La prueba del probador que está en marcha. Vive fuera de la pantalla del probador para que se pueda seguir usando
 * la app mientras se genera: sigue consultando el estado aunque cambies de pantalla, y el aviso de la barra
 * inferior (TryOnIndicator) enseña el progreso y avisa cuando está lista. Sobrevive a recargar la página.
 */
@Injectable({ providedIn: 'root' })
export class TryOnJobs {
  private readonly api = inject(TryOnApi);

  readonly job = signal<TryOnJob | null>(null);
  /** Lo que se pidió (modelo, prendas...), para que el probador lo vuelva a mostrar al abrirlo. */
  readonly request = signal<TryOnRequest | null>(null);
  /** Clave del error al pedir o consultar la prueba (sin conexión, servicio caído...). */
  readonly error = signal<string | null>(null);
  /** Ya se ha visto el resultado en el probador: el aviso global deja de mostrarse. */
  readonly seen = signal(false);

  readonly running = computed(() => ['QUEUED', 'RUNNING'].includes(this.job()?.status ?? ''));
  /** Progreso total de 0 a 1: prendas terminadas más el paso de la actual. */
  readonly progress = computed(() => {
    const j = this.job();
    if (!j) return 0;
    if (j.status === 'DONE') return 1;
    if (j.status !== 'RUNNING' || !j.garments) return 0;
    const current = j.steps ? j.step / j.steps : 0;
    return Math.min(1, (Math.max(0, j.garment - 1) + current) / j.garments);
  });

  private timer?: ReturnType<typeof setTimeout>;

  constructor() {
    const saved = this.load();
    if (saved) {
      this.request.set(saved.request);
      this.seen.set(saved.seen);
      this.poll(saved.jobId);
    }
  }

  async start(request: TryOnRequest): Promise<void> {
    this.stopPolling();
    this.error.set(null);
    this.seen.set(false);
    this.request.set(request);
    try {
      const job = await firstValueFrom(this.api.start(request));
      this.job.set(job);
      this.save();
      if (this.running()) this.schedule(job.id);
    } catch (e) {
      this.job.set(null);
      this.error.set(messageKeyOf(e));
    }
  }

  async cancel(): Promise<void> {
    const j = this.job();
    if (!j || !this.running()) return;
    this.stopPolling();
    try {
      this.job.set(await firstValueFrom(this.api.cancel(j.id)));
    } catch {
      this.job.set({ ...j, status: 'CANCELLED' });
    }
    this.save();
  }

  markSeen(): void {
    if (this.job()?.status !== 'DONE' || this.seen()) return;
    this.seen.set(true);
    this.save();
  }

  /** Olvida la prueba (p. ej. «Ver sin prendas» o al cerrar sesión). */
  clear(): void {
    this.stopPolling();
    this.job.set(null);
    this.request.set(null);
    this.error.set(null);
    sessionStorage.removeItem(STORAGE_KEY);
  }

  private async poll(id: string): Promise<void> {
    try {
      const job = await firstValueFrom(this.api.job(id));
      this.job.set(job);
      this.error.set(null);
      this.save();
      if (this.running()) this.schedule(id);
    } catch (e) {
      const status = (e as { status?: number }).status;
      if (status === 404 || status === 401 || status === 403) {
        this.clear();   // el servidor ya no la conoce (reiniciado, caducada) o no hay sesión
      } else {
        this.error.set(messageKeyOf(e));
        this.schedule(id, POLL_MS * 4);   // sin conexión: se reintenta más despacio
      }
    }
  }

  private schedule(id: string, ms = POLL_MS): void {
    clearTimeout(this.timer);
    this.timer = setTimeout(() => void this.poll(id), ms);
  }

  private stopPolling(): void {
    clearTimeout(this.timer);
  }

  private save(): void {
    const j = this.job();
    const r = this.request();
    if (!j || !r) return;
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify({ jobId: j.id, request: r, seen: this.seen() }));
  }

  private load(): { jobId: string; request: TryOnRequest; seen: boolean } | null {
    try {
      const raw = sessionStorage.getItem(STORAGE_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  }
}
