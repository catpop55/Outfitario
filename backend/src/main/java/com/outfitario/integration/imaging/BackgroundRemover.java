package com.outfitario.integration.imaging;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;

/**
 * Quita el fondo a la foto de una prenda con el servicio de imágenes (tryon-service, endpoint /cutout, modelo
 * ISNet). Devuelve un PNG con transparencia recortado a la prenda.
 * <p>
 * Es una mejora opcional: si el servicio está apagado, desactivado o no distingue la prenda, devuelve vacío y la
 * prenda se queda con su foto original.
 */
@Component
@Slf4j
public class BackgroundRemover {

    private final RestClient http;
    private final boolean enabled;

    public BackgroundRemover(@Value("${outfitario.imaging.cutout.url:${outfitario.tryon.url:http://127.0.0.1:8090}}") String baseUrl,
                             @Value("${outfitario.imaging.cutout.enabled:true}") boolean enabled) {
        HttpClient jdk = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(jdk);
        factory.setReadTimeout(Duration.ofSeconds(30));
        this.http = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** PNG de la prenda sin fondo, o vacío si no se ha podido recortar. */
    public Optional<byte[]> remove(byte[] image) {
        if (!enabled) return Optional.empty();
        LinkedMultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("image", new ByteArrayResource(image) {
            @Override
            public String getFilename() {
                return "garment.jpg";
            }
        });
        try {
            byte[] png = http.post().uri("/cutout").contentType(MediaType.MULTIPART_FORM_DATA).body(form)
                    .retrieve().body(byte[].class);
            return Optional.ofNullable(png).filter(b -> b.length > 0);
        } catch (RestClientException e) {
            log.warn("No se ha podido quitar el fondo: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
