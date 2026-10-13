package com.outfitario.outfit;

import com.outfitario.catalog.Slot;
import com.outfitario.wardrobe.GarmentDtos.GarmentResponse;
import com.outfitario.wardrobe.Season;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class OutfitDtos {

    private OutfitDtos() {}

    /** score de 0 a 100 · breakdown: cada criterio de 0 a 1 · reasons: claves i18n con parámetros. */
    public record OutfitResponse(String id, String name, OutfitStatus status, OutfitSource source, String occasionCode,
                                 Season season, Double temperatureC, double score, Map<String, Object> breakdown,
                                 List<String> reasons, boolean favorite, Instant createdAt,
                                 List<GarmentResponse> garments) {}

    /**
     * @param temperatureC    opcional: si no se indica, se usa la temporada actual
     * @param pinnedGarmentId opcional: «outfits con esta prenda»
     */
    public record GenerateRequest(@NotBlank @Size(max = 30) String occasionCode,
                                  @DecimalMin("-30") @DecimalMax("50") Double temperatureC,
                                  @Size(max = 36) String pinnedGarmentId,
                                  @Min(1) @Max(10) Integer count) {}

    /** missing: huecos sin prendas para poder vestir · lowScores: ninguna combinación llega a 60 puntos. */
    public record GenerateResponse(List<OutfitResponse> outfits, List<Slot> missing, boolean lowScores) {}

    public record FeedbackRequest(@NotNull FeedbackType type, FeedbackReason reason) {}

    public record OutfitUpdateRequest(@Size(max = 80) String name, Boolean favorite) {}
}
