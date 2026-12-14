package com.outfitario.tryon;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;

/** Probador virtual (PROTOTIPO). Las fotos de los modelos son públicas: son personas ficticias generadas por IA. */
@RestController
@RequestMapping("/api/v1/tryon")
@RequiredArgsConstructor
public class TryOnController {

    private final TryOnClient client;
    private final TryOnService service;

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

    /** Devuelve la imagen del modelo con las prendas puestas (puede tardar: una pasada por prenda). */
    @PostMapping(produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> tryOn(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody TryOnRequest request) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(service.tryOn(jwt.getSubject(), request));
    }
}
