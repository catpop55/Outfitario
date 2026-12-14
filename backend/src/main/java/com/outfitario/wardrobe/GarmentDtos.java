package com.outfitario.wardrobe;

import com.outfitario.catalog.Slot;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/** DTOs como records: inmutables y sin exponer las entidades JPA en la API. */
public final class GarmentDtos {

    private GarmentDtos() {}

    /** hex = color del catálogo · detectedHex = tono exacto medido en la foto (null si se eligió a mano). */
    public record ColorDto(String code, String hex, String detectedHex, int percentage, boolean primary) {}

    public record GarmentResponse(
            String id,
            String name,
            String notes,
            String categoryCode,
            boolean categoryConfirmed,
            Slot slot,
            GarmentStatus status,
            GarmentSource source,
            int formality,
            int warmth,
            boolean favorite,
            int timesWorn,
            LocalDate lastWornOn,
            String patternCode,
            String materialCode,
            List<ColorDto> colors,
            Set<String> styles,
            Set<Season> seasons,
            String imageUrl,
            String cutoutUrl,       // la prenda sin fondo (PNG transparente), si se ha podido recortar
            String thumbnailUrl,    // sin fondo si hay recorte
            boolean aiSuggested,
            Instant createdAt) {}

    /**
     * PATCH parcial: los campos null no se modifican.
     * En patternCode y materialCode, una cadena vacía borra el valor.
     * colorCodes va ordenado del color principal al menos presente.
     */
    public record GarmentUpdateRequest(
            @Size(max = 80) String name,
            @Size(max = 500) String notes,
            @Size(max = 40) String categoryCode,
            @Size(max = 30) String patternCode,
            @Size(max = 30) String materialCode,
            @Size(min = 1, max = 3) List<@Size(max = 30) String> colorCodes,
            @Size(max = 5) Set<@Size(max = 30) String> styleCodes,
            @Min(1) @Max(5) Integer formality,
            @Min(1) @Max(5) Integer warmth,
            Boolean favorite,
            Set<Season> seasons,
            GarmentStatus status,
            Boolean confirm) {}

    /** Día en que se llevó la prenda (si no se indica, hoy). */
    public record WornRequest(LocalDate date) {}
}
