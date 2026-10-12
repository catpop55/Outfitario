package com.outfitario.wardrobe;

import com.outfitario.catalog.Slot;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** DTOs como records: inmutables y sin exponer las entidades JPA en la API. */
public final class GarmentDtos {

    private GarmentDtos() {}

    public record ColorDto(String code, String hex, int percentage, boolean primary) {}

    public record GarmentResponse(
            String id,
            String name,
            String categoryCode,
            Slot slot,
            GarmentStatus status,
            int formality,
            int warmth,
            boolean favorite,
            int timesWorn,
            List<ColorDto> colors,
            Set<String> styles,
            Set<Season> seasons) {

        public static GarmentResponse from(Garment g) {
            return new GarmentResponse(
                    g.getPublicId(),
                    g.getName(),
                    g.getCategory().getCode(),
                    g.getCategory().getSlot(),
                    g.getStatus(),
                    g.getFormality(),
                    g.getWarmth(),
                    g.isFavorite(),
                    g.getTimesWorn(),
                    g.getColors().stream()
                            .sorted(Comparator.comparingInt(GarmentColor::getPercentage).reversed())
                            .map(c -> new ColorDto(c.getColor().getCode(), c.getColor().getHex(),
                                    c.getPercentage(), c.isPrimary()))
                            .toList(),
                    g.getStyles().stream().map(s -> s.getCode()).collect(Collectors.toSet()),
                    Set.copyOf(g.getSeasons()));
        }
    }

    /** PATCH parcial: los campos null no se modifican. */
    public record GarmentUpdateRequest(
            @Size(max = 80) String name,
            @Size(max = 500) String notes,
            @Min(1) @Max(5) Integer formality,
            @Min(1) @Max(5) Integer warmth,
            Boolean favorite,
            Set<Season> seasons,
            Boolean confirm) {}
}
