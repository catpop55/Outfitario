package com.outfitario.recommendation;

import com.outfitario.catalog.Slot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Criterio de armonía de color del motor (peso 25 %).
 * Se evalúa el color principal de cada prenda:
 * <ol>
 *   <li><b>Rueda cromática.</b> Los neutros (negro, blanco, gris, beige, marino, vaquero...) combinan con todo;
 *       entre los colores «con tono» se mira la distancia en la rueda (monocromo, análogos, tríada,
 *       complementarios o choque).</li>
 *   <li><b>Proporción.</b> Cada par pesa según la superficie que ocupan las dos prendas: un choque entre el
 *       jersey y el pantalón se nota mucho más que entre los zapatos y el bolso.</li>
 *   <li><b>Intensidad.</b> Los tonos apagados o pastel combinan con más facilidad; dos colores muy vivos que
 *       no son vecinos resultan chillones.</li>
 *   <li><b>Claridad.</b> Un outfit con contraste claro/oscuro, o todo en el mismo tono, queda intencionado;
 *       uno con prendas «casi iguales pero no» (blanco con blanco roto, negro con gris marengo) parece un
 *       error de combinación.</li>
 * </ol>
 */
public final class ColorHarmony {

    private ColorHarmony() {}

    public enum Relation { MONOCHROME, ANALOGOUS, TRIADIC, COMPLEMENTARY, CLASH }

    /**
     * Color principal de una prenda: código del catálogo, hex, si el catálogo lo considera neutro
     * y el hueco que ocupa (para saber cuánta superficie del outfit cubre; null = prenda principal).
     */
    public record GarmentColor(String code, String hex, boolean neutral, Slot slot) {
        public GarmentColor(String code, String hex, boolean neutral) {
            this(code, hex, neutral, null);
        }
    }

    public record Result(double score, List<String> reasons) {}

    /** Por debajo de esta saturación (HSL) un color «con tono» se comporta como neutro. */
    static final double MIN_SATURATION = 0.15;
    /** Más de 3 colores con tono distintos: −0,15 por cada uno de más. */
    static final double EXTRA_COLOR_PENALTY = 0.15;
    /** Penalización máxima por falta de contraste de claridad (ni contraste ni tono sobre tono). */
    static final double FLAT_LIGHTNESS_PENALTY = 0.06;
    /** Penalización máxima por dos prendas grandes de colores casi iguales pero distintos. */
    static final double NEAR_MISS_PENALTY = 0.10;

    /** Superficie aproximada que ocupa cada hueco en un outfit (proporción visual). */
    static double area(Slot slot) {
        if (slot == null) return 0.30;
        return switch (slot) {
            case ONE_PIECE -> 0.55;
            case OUTERWEAR -> 0.40;
            case TOP, BOTTOM -> 0.30;
            case MIDLAYER -> 0.25;
            case FOOTWEAR -> 0.10;
            case BAG -> 0.08;
            case HEADWEAR -> 0.06;
            case ACCESSORY -> 0.04;
        };
    }

    static boolean isMain(Slot slot) {
        return slot == null || Set.of(Slot.TOP, Slot.MIDLAYER, Slot.BOTTOM, Slot.ONE_PIECE, Slot.OUTERWEAR).contains(slot);
    }

    public static Relation relation(double hueDistance) {
        if (hueDistance < 15) return Relation.MONOCHROME;
        if (hueDistance <= 40) return Relation.ANALOGOUS;
        if (hueDistance >= 100 && hueDistance < 130) return Relation.TRIADIC;
        if (hueDistance >= 130) return Relation.COMPLEMENTARY;   // incluye los complementarios divididos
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

    /**
     * Nota de un par teniendo en cuenta la intensidad (croma HSL, 0-1) de los dos colores.
     * Si los dos son apagados o pastel, la nota se acerca a 1 (combinan con suavidad);
     * si los dos son muy vivos y no son de la misma familia, baja un poco.
     */
    static double pairScore(Relation r, double chroma1, double chroma2) {
        double base = pairScore(r);
        double intensity = Math.sqrt(chroma1 * chroma2);
        double soft = 0.6 * Math.max(0, 1 - intensity / 0.5);
        double loud = (r == Relation.MONOCHROME || r == Relation.ANALOGOUS)
                ? 0 : 0.10 * Math.max(0, intensity - 0.65) / 0.35;
        return clamp(base + (1 - base) * soft - loud);
    }

    /** Puntuación entre 0 y 1 con los motivos (claves i18n) que se enseñan al usuario. */
    public static Result score(List<GarmentColor> colors) {
        // Colores con tono agrupados por código: superficie total y cuántas prendas lo llevan
        Map<String, Double> chromaticArea = new LinkedHashMap<>();
        Map<String, Integer> chromaticCount = new LinkedHashMap<>();
        Map<String, String> hexOf = new LinkedHashMap<>();
        for (GarmentColor c : colors) {
            if (c.neutral() || hsl(c.hex()).saturation() < MIN_SATURATION) continue;
            chromaticArea.merge(c.code(), area(c.slot()), Double::sum);
            chromaticCount.merge(c.code(), 1, Integer::sum);
            hexOf.putIfAbsent(c.code(), c.hex());
        }
        List<String> reasons = new ArrayList<>();
        double score;
        if (chromaticArea.isEmpty()) {
            score = 0.90;
            reasons.add(isTonal(colors) ? "color.tonal" : "color.allNeutrals");
        } else if (chromaticArea.size() == 1) {
            String code = chromaticArea.keySet().iterator().next();
            score = 1.0;
            // Repetir el color de acento en otra prenda (p. ej. jersey y bolso) une el look
            reasons.add((chromaticCount.get(code) > 1 ? "color.echo:" : "color.neutralsWithAccent:") + code);
        } else {
            record Pair(String reason, double score, double weight) {}
            List<String> codes = List.copyOf(chromaticArea.keySet());
            List<Pair> pairs = new ArrayList<>();
            for (int i = 0; i < codes.size(); i++) {
                for (int j = i + 1; j < codes.size(); j++) {
                    ColorMath.Hsl a = hsl(hexOf.get(codes.get(i)));
                    ColorMath.Hsl b = hsl(hexOf.get(codes.get(j)));
                    Relation r = relation(ColorMath.hueDistance(a.hue(), b.hue()));
                    pairs.add(new Pair("color." + r.name().toLowerCase() + ":" + codes.get(i) + "+" + codes.get(j),
                            pairScore(r, chroma(a), chroma(b)),
                            chromaticArea.get(codes.get(i)) * chromaticArea.get(codes.get(j))));
                }
            }
            double totalWeight = pairs.stream().mapToDouble(Pair::weight).sum();
            score = pairs.stream().mapToDouble(p -> p.score() * p.weight()).sum() / totalWeight
                    - EXTRA_COLOR_PENALTY * Math.max(0, codes.size() - 3);   // regla: máx. 3 colores con tono
            // El motivo que se enseña primero es el del par más visible
            pairs.stream().sorted(Comparator.comparingDouble(Pair::weight).reversed())
                    .forEach(p -> reasons.add(p.reason()));
        }
        score -= FLAT_LIGHTNESS_PENALTY * (1 - lightnessFactor(colors));
        score -= NEAR_MISS_PENALTY * nearMiss(colors);
        return new Result(clamp(score), reasons);
    }

    /** Croma HSL (0-1): lo «vivo» que es un color, independientemente de lo claro u oscuro. */
    static double chroma(ColorMath.Hsl c) {
        return c.saturation() * (1 - Math.abs(2 * c.lightness() - 1));
    }

    /** Rango de claridad L* (CIELAB, 0-100) entre las prendas principales; null si hay menos de dos. */
    static Double lightnessRange(List<GarmentColor> colors) {
        List<Double> l = colors.stream().filter(c -> isMain(c.slot()))
                .map(c -> lab(c.hex()).l()).toList();
        if (l.size() < 2) return null;
        return l.stream().mapToDouble(Double::doubleValue).max().orElse(0)
                - l.stream().mapToDouble(Double::doubleValue).min().orElse(0);
    }

    /**
     * 1 si el outfit tiene un contraste de claridad claro (≥ 25 de L*) o es tono sobre tono (≤ 4);
     * baja hacia 0 en la zona intermedia, donde las prendas ni contrastan ni coinciden.
     */
    static double lightnessFactor(List<GarmentColor> colors) {
        Double range = lightnessRange(colors);
        if (range == null) return 1;
        double tonal = clamp((12 - range) / 8);
        double contrast = clamp((range - 12) / 13);
        return Math.max(tonal, contrast);
    }

    static boolean isTonal(List<GarmentColor> colors) {
        Double range = lightnessRange(colors);
        return range != null && range <= 4;
    }

    /**
     * 0-1: cuánto se parecen dos prendas principales de colores distintos que casi coinciden.
     * Con CIEDE2000 por debajo de 2 son el mismo color; entre 7 y 2 «casi iguales» (penalización completa);
     * a partir de 13 ya se ve que son colores distintos a propósito.
     */
    static double nearMiss(List<GarmentColor> colors) {
        List<GarmentColor> main = colors.stream().filter(c -> isMain(c.slot())).toList();
        double worst = 0;
        for (int i = 0; i < main.size(); i++) {
            for (int j = i + 1; j < main.size(); j++) {
                if (main.get(i).code().equals(main.get(j).code())) continue;
                double d = ColorMath.deltaE2000(lab(main.get(i).hex()), lab(main.get(j).hex()));
                if (d < 2) continue;
                worst = Math.max(worst, clamp((13 - d) / 6));
            }
        }
        return worst;
    }

    // El catálogo tiene unos 30 colores y el motor evalúa miles de combinaciones: se cachean las conversiones
    private static final Map<String, ColorMath.Hsl> HSL = new ConcurrentHashMap<>();
    private static final Map<String, ColorMath.Lab> LAB = new ConcurrentHashMap<>();

    private static ColorMath.Hsl hsl(String hex) {
        return HSL.computeIfAbsent(hex, ColorMath::hsl);
    }

    private static ColorMath.Lab lab(String hex) {
        return LAB.computeIfAbsent(hex, ColorMath::lab);
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }
}
