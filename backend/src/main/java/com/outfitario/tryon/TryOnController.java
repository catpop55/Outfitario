package com.outfitario.tryon;

import com.outfitario.integration.storage.SignedUrlService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** Probador virtual (PROTOTIPO). Las fotos de los modelos son públicas: son personas ficticias generadas por IA. */
@RestController
@RequestMapping("/api/v1/tryon")
@RequiredArgsConstructor
public class TryOnController {

    private static final Duration RESULT_URL_TTL = Duration.ofHours(1);

    private final TryOnClient client;
    private final TryOnJobs jobs;
    private final SignedUrlService signedUrls;
    private final Clock clock;

    @GetMapping("/models")
    public List<TryOnClient.ModelInfo> models() {
        return client.models();
    }

    @GetMapping(value = "/models/{id:[a-z0-9_-]{1,40}}/image", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> modelImage(@PathVariable String id) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePublic())
                .body(client.modelImage(id));
    }

    /**
     * Pide una prueba: responde al momento (202) con el trabajo encolado; la imagen se genera en segundo plano.
     * Si ya estaba generada, el trabajo llega terminado y con la URL del resultado.
     */
    @PostMapping
    public ResponseEntity<TryOnJobResponse> tryOn(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody TryOnRequest request) {
        TryOnJobs.Job job = jobs.submit(jwt.getSubject(), request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).cacheControl(CacheControl.noStore()).body(toResponse(job));
    }

    /** Estado de la prueba (la web lo consulta cada poco mientras se genera). */
    @GetMapping("/jobs/{id}")
    public ResponseEntity<TryOnJobResponse> job(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(toResponse(jobs.get(jwt.getSubject(), id)));
    }

    @DeleteMapping("/jobs/{id}")
    public TryOnJobResponse cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return toResponse(jobs.cancel(jwt.getSubject(), id));
    }

    private TryOnJobResponse toResponse(TryOnJobs.Job job) {
        int step = 0, steps = 0;
        if (job.status() == TryOnJobs.Status.RUNNING) {
            TryOnClient.Progress p = client.progress().filter(TryOnClient.Progress::busy).orElse(null);
            if (p != null) {
                step = p.step();
                steps = p.total();
            }
        }
        Instant from = job.startedAt() != null ? job.startedAt() : job.createdAt();
        Instant to = job.finishedAt() != null ? job.finishedAt() : Instant.now(clock);
        return new TryOnJobResponse(job.id(), job.status(), jobs.queuePosition(job), job.garment(), job.garments(),
                step, steps, Duration.between(from, to).toSeconds(),
                job.status() == TryOnJobs.Status.DONE ? signedUrls.sign(job.resultKey(), RESULT_URL_TTL) : null,
                job.messageKey());
    }
}
