package com.outfitario.integration.storage;

import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.UncheckedIOException;
import java.time.Duration;

/** Sirve imágenes privadas solo con una URL firmada y vigente (en producción las sirve S3 con URL prefirmada). */
@RestController
@RequestMapping("/api/v1/media")
@RequiredArgsConstructor
public class MediaController {

    private final SignedUrlService signedUrls;
    private final StorageService storage;

    @GetMapping
    public ResponseEntity<byte[]> get(@RequestParam String key, @RequestParam long exp, @RequestParam String sig) {
        if (!signedUrls.isValid(key, exp, sig)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        byte[] body;
        try {
            body = storage.get(key);
        } catch (UncheckedIOException e) {
            return ResponseEntity.notFound().build();   // la imagen se borró (prenda eliminada)
        }
        MediaType type = key.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok()
                .contentType(type)
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(10)).cachePrivate())
                .header("X-Content-Type-Options", "nosniff")
                .body(body);
    }
}
