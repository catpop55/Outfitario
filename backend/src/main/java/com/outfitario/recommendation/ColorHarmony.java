package com.outfitario.recommendation;

import java.util.ArrayList;
import java.util.List;

/**
 * Criterio de armonía de color del motor (peso 25 %).
 * Se evalúa el color principal de cada prenda. Los neutros (negro, blanco, gris, beige, marino,
 * vaquero...) combinan con todo; entre los colores «con tono» se mira la distancia en la rueda.
 */
public final class ColorHarmony {

    private ColorHarmony() {}

    public enum Relation { MONOCHROME, ANALOGOUS, TRIADIC, COMPLEMENTARY, CLASH }

    /** Color principal de una prenda: código del catálogo, hex medido y si el catálogo lo considera neutro. */
    public record GarmentColor(String code, String hex, boolean neutral) {}

    public record Result(double score, List<String> reasons) {}

    public static Relation relation(double hueDistance) {
        if (hueDistance < 15) return Relation.MONOCHROME;
        if (hueDistance <= 40) return Relation.ANALOGOUS;
        if (hueDistance >= 105 && hueDistance <= 135) return Relation.TRIADIC;
        if (hueDistance >= 150) return Relation.COMPLEMENTARY;
        return Relation.CLASH;
    }

    static double pairScore(Relation r) {
        return switch (r) {
            case MONOCHROME -> 0.95;
            case ANALOGOUS -> 0.90;
            case COMPLEMENTARY -> 0.80;
            case TRIADIC -> 0.65;
            case CLASH -> 0.30;
        };
    }

    /** Puntuación entre 0 y 1 con los motivos (claves i18n) que se enseñan al usuario. */
    public static Result score(List<GarmentColor> colors) {
        List<GarmentColor> chromatic = colors.stream()
                .filter(c -> !c.neutral() && ColorMath.hsl(c.hex()).saturation() >= 0.15)
                .toList();
        List<String> reasons = new ArrayList<>();
        if (chromatic.isEmpty()) {
            reasons.add("color.allNeutrals");
            return new Result(0.90, reasons);
        }
        if (chromatic.size() == 1) {
            reasons.add("color.neutralsWithAccent:" + chromatic.get(0).code());
            return new Result(1.0, reasons);
        }
        double sum = 0;
        int pairs = 0;
        for (int i = 0; i < chromatic.size(); i++) {
            for (int j = i + 1; j < chromatic.size(); j++) {
                double d = ColorMath.hueDistance(ColorMath.hsl(chromatic.get(i).hex()).hue(),
                        ColorMath.hsl(chromatic.get(j).hex()).hue());
                Relation r = relation(d);
                sum += pairScore(r);
                pairs++;
                reasons.add("color." + r.name().toLowerCase() + ":" + chromatic.get(i).code() + "+" + chromatic.get(j).code());
            }
        }
        double score = sum / pairs - 0.15 * Math.max(0, chromatic.size() - 3);   // regla: máx. 3 colores con tono
        return new Result(Math.max(0, Math.min(1, score)), reasons);
    }
}
