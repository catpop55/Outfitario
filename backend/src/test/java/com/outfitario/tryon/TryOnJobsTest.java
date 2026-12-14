package com.outfitario.tryon;

import com.outfitario.common.DomainException;
import com.outfitario.common.NotFoundException;
import com.outfitario.common.ServiceUnavailableException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Cola de pruebas del probador, con el servicio simulado: la generación la controla cada test. */
class TryOnJobsTest {

    private static final TryOnRequest REQUEST = new TryOnRequest("lucia", List.of("tee"), 42);

    private final TryOnService service = mock(TryOnService.class);
    private TryOnJobs jobs;
    /** Mientras no se abra, la generación simulada se queda «trabajando». */
    private final CountDownLatch release = new CountDownLatch(1);

    @BeforeEach
    void setUp() {
        jobs = new TryOnJobs(service, Clock.systemUTC());
        when(service.prepare(anyString(), any())).thenAnswer(inv ->
                new TryOnService.Plan("lucia", List.of(), "model", 42, "users/" + inv.getArgument(0) + "/tryon/x.png"));
        when(service.generate(any(), any(), any())).thenAnswer(inv -> {
            IntConsumer onGarment = inv.getArgument(1);
            BooleanSupplier cancelled = inv.getArgument(2);
            onGarment.accept(1);
            release.await(5, TimeUnit.SECONDS);
            return !cancelled.getAsBoolean();
        });
    }

    @AfterEach
    void tearDown() {
        release.countDown();
        jobs.shutdown();
    }

    @Test
    void respondeAlMomentoYLaPruebaSeGeneraEnSegundoPlano() throws Exception {
        TryOnJobs.Job job = jobs.submit("u1", REQUEST);
        assertThat(job.status()).isIn(TryOnJobs.Status.QUEUED, TryOnJobs.Status.RUNNING);

        await(() -> job.status() == TryOnJobs.Status.RUNNING && job.garment() == 1);   // poniéndose la 1.ª prenda
        assertThat(job.startedAt()).isNotNull();

        release.countDown();
        await(() -> job.status() == TryOnJobs.Status.DONE);
        assertThat(jobs.get("u1", job.id())).isSameAs(job);
    }

    @Test
    void siYaEstabaGeneradaNoSeEncola() {
        when(service.isCached(any())).thenReturn(true);

        TryOnJobs.Job job = jobs.submit("u1", REQUEST);

        assertThat(job.status()).isEqualTo(TryOnJobs.Status.DONE);
        verify(service, never()).generate(any(), any(), any());
    }

    @Test
    void unaPruebaNuevaCancelaLaAnteriorDelMismoUsuarioPeroNoLasDeOtros() throws Exception {
        TryOnJobs.Job first = jobs.submit("u1", REQUEST);
        await(() -> first.status() == TryOnJobs.Status.RUNNING);
        TryOnJobs.Job other = jobs.submit("u2", REQUEST);
        TryOnJobs.Job second = jobs.submit("u1", REQUEST);

        assertThat(first.status()).isEqualTo(TryOnJobs.Status.CANCELLED);
        assertThat(other.status()).isEqualTo(TryOnJobs.Status.QUEUED);
        assertThat(second.status()).isEqualTo(TryOnJobs.Status.QUEUED);
        assertThat(jobs.queuePosition(second)).isEqualTo(1);   // por delante, la de u2
    }

    @Test
    void otroUsuarioNoVeNiCancelaLaPrueba() {
        TryOnJobs.Job job = jobs.submit("u1", REQUEST);

        assertThatThrownBy(() -> jobs.get("u2", job.id())).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> jobs.cancel("u2", job.id())).isInstanceOf(NotFoundException.class);
        assertThat(job.status()).isNotEqualTo(TryOnJobs.Status.CANCELLED);
    }

    @Test
    void siElServicioNoRespondeLaPruebaFallaConSuMotivo() throws Exception {
        doThrow(new ServiceUnavailableException("tryon.unavailable")).when(service).generate(any(), any(), any());

        TryOnJobs.Job job = jobs.submit("u1", REQUEST);

        await(() -> job.status() == TryOnJobs.Status.FAILED);
        assertThat(job.messageKey()).isEqualTo("tryon.unavailable");
    }

    @Test
    void losErroresDeLaPeticionSalenAlMomento() {
        when(service.prepare(eq("u1"), any())).thenThrow(new DomainException("tryon.nothingToWear"));

        assertThatThrownBy(() -> jobs.submit("u1", REQUEST)).hasMessage("tryon.nothingToWear");
    }

    private static void await(BooleanSupplier condition) throws InterruptedException {
        long until = System.currentTimeMillis() + 5000;
        while (!condition.getAsBoolean()) {
            if (System.currentTimeMillis() > until) throw new AssertionError("no se ha cumplido a tiempo");
            Thread.sleep(10);
        }
    }
}
