package com.outfitario.integration.ai;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

/** Resultado estructurado del análisis. Con Claude, el JSON Schema se genera a partir de este record. */
public record GarmentAnalysis(
        @JsonPropertyDescription("Código de categoría del catálogo, p. ej. JEANS, SHIRT, SNEAKERS")
        String categoryCode,
        @JsonPropertyDescription("Códigos de color del catálogo, del más al menos presente")
        List<String> colorCodes,
        @JsonPropertyDescription("Código de estampado: SOLID, STRIPES, CHECKS, FLORAL...")
        String patternCode,
        @JsonPropertyDescription("Código de material probable: COTTON, DENIM, WOOL...")
        String materialCode,
        @JsonPropertyDescription("Códigos de estilo: CASUAL, SMART_CASUAL, FORMAL...")
        List<String> styleCodes,
        @JsonPropertyDescription("Formalidad de 1 (deportivo) a 5 (etiqueta)")
        int formality,
        @JsonPropertyDescription("Abrigo de 1 (muy fresco) a 5 (muy abrigado)")
        int warmth,
        @JsonPropertyDescription("Temporadas: SPRING, SUMMER, AUTUMN, WINTER")
        List<String> seasons,
        @JsonPropertyDescription("Confianza global entre 0 y 1")
        double confidence,
        @JsonPropertyDescription("true si la foto no muestra una prenda de ropa")
        boolean notAGarment) {

    /** Valores neutros para el modo gratuito: el usuario completa el formulario. */
    public static GarmentAnalysis empty() {
        return new GarmentAnalysis(null, List.of(), "SOLID", null, List.of(), 3, 3, List.of(), 0.0, false);
    }
}
