package com.outfitario.tryon;

/**
 * Estado de una prueba para la web. Mientras se genera, {@code garment}/{@code garments} dicen qué prenda se está
 * poniendo y {@code step}/{@code steps} por qué paso de la IA va (0 si no se sabe). Al terminar, {@code resultUrl}
 * es una URL firmada y temporal de la imagen.
 */
public record TryOnJobResponse(
        String id,
        TryOnJobs.Status status,
        int queuePosition,
        int garment,
        int garments,
        int step,
        int steps,
        long elapsedSeconds,
        String resultUrl,
        String messageKey) {}
