package com.outfitario.tryon;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Qué probar: un modelo, hasta 3 prendas del armario, si las fotos son en plano y la semilla (otra semilla = otra
 * variante del mismo resultado).
 */
public record TryOnRequest(
        @NotBlank @Pattern(regexp = "[a-z0-9_-]{1,40}") String modelId,
        @NotEmpty @Size(max = TryOnService.MAX_GARMENTS) List<@NotBlank String> garmentIds,
        boolean flatLay,
        @Min(0) @Max(9999) int seed) {
}
