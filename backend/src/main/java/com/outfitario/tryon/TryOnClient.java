package com.outfitario.tryon;

import com.outfitario.common.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;

/**
 * Cliente del servicio del probador virtual (tryon-service, Python + FASHN VTON). PROTOTIPO: el servicio corre en
 * la misma máquina y tarda de 2-3 s (GPU de servidor) a ~35 s (portátil) por prenda.
 */
@Component
public class TryOnClient {

    public record ModelInfo(String id, String name, String description) {}

    /** Paso de difusión de la generación en curso en el servicio (solo hay una a la vez). */
    public record Progress(boolean busy, int step, int total) {}

    private final RestClient http;
    /** Para consultas rápidas (progreso): si el servicio tarda, mejor no saberlo que bloquear la respuesta. */
    private final RestClient quick;
    /** Pasos del modelo de difusión: el tiempo es proporcional. Con 15-20 la calidad es igual que con 30 (probado). */
    private final int steps;

    public TryOnClient(@Value("${outfitario.tryon.url:http://127.0.0.1:8090}") String baseUrl,
                       @Value("${outfitario.tryon.steps:20}") int steps) {
        this.steps = steps;
        HttpClient jdk = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(jdk);
        factory.setReadTimeout(Duration.ofMinutes(5));
        this.http = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
        JdkClientHttpRequestFactory quickFactory = new JdkClientHttpRequestFactory(jdk);
        quickFactory.setReadTimeout(Duration.ofSeconds(1));
        this.quick = RestClient.builder().baseUrl(baseUrl).requestFactory(quickFactory).build();
    }

    public List<ModelInfo> models() {
        return call(() -> http.get().uri("/models").retrieve().body(new ParameterizedTypeReference<List<ModelInfo>>() {}));
    }

    public java.util.Optional<Progress> progress() {
        try {
            return java.util.Optional.ofNullable(quick.get().uri("/progress").retrieve().body(Progress.class));
        } catch (RestClientException e) {
            return java.util.Optional.empty();
        }
    }

    public byte[] modelImage(String modelId) {
        return call(() -> http.get().uri("/models/{id}/image", modelId).retrieve().body(byte[].class));
    }

    /**
     * Viste a la persona con una prenda. La persona es un modelo (`modelId`) o la imagen de la pasada anterior
     * (`person`), para ir poniendo varias prendas una tras otra.
     */
    public byte[] tryOn(String modelId, byte[] person, byte[] garment, String category, String photoType, int seed) {
        LinkedMultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("garment", file(garment, "garment.jpg"));
        form.add("category", category);
        form.add("photo_type", photoType);
        form.add("seed", String.valueOf(seed));
        form.add("steps", String.valueOf(steps));
        if (person != null) form.add("person", file(person, "person.png"));
        else form.add("model_id", modelId);
        return call(() -> http.post().uri("/tryon").contentType(MediaType.MULTIPART_FORM_DATA).body(form)
                .retrieve().body(byte[].class));
    }

    private static ByteArrayResource file(byte[] data, String name) {
        return new ByteArrayResource(data) {
            @Override
            public String getFilename() {
                return name;
            }
        };
    }

    private static <T> T call(java.util.function.Supplier<T> request) {
        try {
            return request.get();
        } catch (RestClientException e) {
            throw new ServiceUnavailableException("tryon.unavailable", e);
        }
    }
}
