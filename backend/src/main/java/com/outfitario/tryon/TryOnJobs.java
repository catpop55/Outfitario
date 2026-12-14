package com.outfitario.tryon;

import com.outfitario.common.NotFoundException;
import com.outfitario.common.ServiceUnavailableException;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Cola de pruebas del probador. Generar tarda (~35 s por prenda en el portátil), así que la petición solo encola el
 * trabajo y responde al momento; la web consulta el estado cada poco y mientras tanto se puede seguir usando la app.
 * <p>
 * PROTOTIPO: la cola está en memoria (si se reinicia el backend, se pierden los trabajos pendientes) y hay un solo
 * hilo, porque la GPU solo puede hacer una generación a la vez. En producción iría en una cola persistente.
 */
@Component
@Slf4j
public class TryOnJobs {

    public enum Status { QUEUED, RUNNING, DONE, FAILED, CANCELLED }

    /** Máximo de trabajos esperando a la vez (de todos los usuarios), para no aceptar esperas absurdas. */
    static final int MAX_QUEUED = 10;
    /** Los trabajos terminados se olvidan pasado este tiempo (el resultado sigue guardado en el almacenamiento). */
    static final Duration KEEP_FINISHED = Duration.ofHours(1);

    /** Estado de un trabajo. Lo escriben el hilo de la cola y las peticiones: los campos que cambian son volatile. */
    public static final class Job {
        private static final AtomicLong SEQUENCE = new AtomicLong();
        final String id = UUID.randomUUID().toString();
        final long order = SEQUENCE.incrementAndGet();   // orden de llegada (dos pueden llegar en el mismo instante)
        final String userPublicId;
        final TryOnService.Plan plan;
        final Instant createdAt;
        volatile Status status = Status.QUEUED;
        volatile int garment;              // prenda que se está poniendo (1, 2, 3...); 0 si aún no ha empezado
        volatile Instant startedAt;
        volatile Instant finishedAt;
        volatile String messageKey;        // por qué ha fallado
        volatile Future<?> future;

        Job(String userPublicId, TryOnService.Plan plan, Instant createdAt) {
            this.userPublicId = userPublicId;
            this.plan = plan;
            this.createdAt = createdAt;
        }

        public String id() { return id; }
        public Status status() { return status; }
        public int garment() { return garment; }
        public int garments() { return plan.garments(); }
        public String resultKey() { return plan.resultKey(); }
        public Instant createdAt() { return createdAt; }
        public Instant startedAt() { return startedAt; }
        public Instant finishedAt() { return finishedAt; }
        public String messageKey() { return messageKey; }

        boolean isActive() {
            return status == Status.QUEUED || status == Status.RUNNING;
        }
    }

    private final TryOnService service;
    private final Clock clock;
    private final Map<String, Job> jobs = new ConcurrentHashMap<>();
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "tryon-worker");
        t.setDaemon(true);
        return t;
    });

    public TryOnJobs(TryOnService service, Clock clock) {
        this.service = service;
        this.clock = clock;
    }

    /**
     * Encola una prueba. Si ya está generada, el trabajo nace terminado. Si el usuario tenía otra en marcha, se
     * cancela: solo tiene sentido esperar a la última que ha pedido.
     */
    public synchronized Job submit(String userPublicId, TryOnRequest request) {
        forgetOldJobs();
        TryOnService.Plan plan = service.prepare(userPublicId, request);   // errores de la petición: aquí, al momento
        jobs.values().stream()
                .filter(j -> j.userPublicId.equals(userPublicId) && j.isActive())
                .forEach(this::cancel);

        Job job = new Job(userPublicId, plan, Instant.now(clock));
        if (service.isCached(plan)) {
            job.status = Status.DONE;
            job.finishedAt = job.createdAt;
            jobs.put(job.id, job);
            return job;
        }
        if (jobs.values().stream().filter(j -> j.status == Status.QUEUED).count() >= MAX_QUEUED) {
            throw new ServiceUnavailableException("tryon.busy");
        }
        jobs.put(job.id, job);
        job.future = worker.submit(() -> run(job));
        return job;
    }

    /** Un trabajo del usuario; de otro usuario o ya olvidado, 404. */
    public Job get(String userPublicId, String jobId) {
        Job job = jobs.get(jobId);
        if (job == null || !job.userPublicId.equals(userPublicId)) {
            throw new NotFoundException("tryon.jobNotFound");
        }
        return job;
    }

    /** Cancela un trabajo. Si ya está generando, termina la prenda en curso (no se puede cortar) y no sigue. */
    public Job cancel(String userPublicId, String jobId) {
        Job job = get(userPublicId, jobId);
        cancel(job);
        return job;
    }

    /** Cuántos trabajos tiene por delante en la cola (incluido el que se está generando). */
    public int queuePosition(Job job) {
        if (job.status != Status.QUEUED) return 0;
        return (int) jobs.values().stream()
                .filter(j -> j.status == Status.RUNNING
                        || (j.status == Status.QUEUED && j.order < job.order))
                .count();
    }

    private void cancel(Job job) {
        if (!job.isActive()) return;
        job.status = Status.CANCELLED;
        job.finishedAt = Instant.now(clock);
        Future<?> f = job.future;
        if (f != null) f.cancel(false);   // si aún estaba en la cola, ya no se ejecuta
    }

    private void run(Job job) {
        if (job.status != Status.QUEUED) return;
        job.status = Status.RUNNING;
        job.startedAt = Instant.now(clock);
        try {
            boolean finished = service.generate(job.plan, n -> job.garment = n, () -> job.status == Status.CANCELLED);
            if (finished && job.status == Status.RUNNING) job.status = Status.DONE;
        } catch (ServiceUnavailableException e) {
            fail(job, "tryon.unavailable");
        } catch (RuntimeException e) {
            log.warn("Probador: ha fallado el trabajo {}", job.id, e);
            fail(job, "tryon.failed");
        } finally {
            if (job.finishedAt == null) job.finishedAt = Instant.now(clock);
        }
    }

    private static void fail(Job job, String messageKey) {
        if (job.status == Status.CANCELLED) return;
        job.messageKey = messageKey;
        job.status = Status.FAILED;
    }

    private void forgetOldJobs() {
        Instant limit = Instant.now(clock).minus(KEEP_FINISHED);
        jobs.values().removeIf(j -> !j.isActive() && j.finishedAt != null && j.finishedAt.isBefore(limit));
    }

    @PreDestroy
    void shutdown() {
        worker.shutdownNow();
    }
}
