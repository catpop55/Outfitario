package com.outfitario.recommendation;

import com.outfitario.recommendation.OutfitEngine.Item;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Conocimiento de estilismo por tipo de prenda (categoría del catálogo), recogido de las reglas habituales
 * de las guías de moda masculina y femenina:
 * <ul>
 *   <li><b>Combinaciones imposibles</b> (eliminatorias): piezas que no tienen sentido juntas aunque la formalidad
 *       numérica se parezca. Por ejemplo, corbata con camiseta, sandalias con plumas, zapatillas de running con
 *       vestido de cóctel o gorra con traje.</li>
 *   <li><b>Combinaciones clásicas y desaconsejadas</b> (criterio «Combinación», 12 %): fórmulas que los estilistas
 *       repiten (camisa con jersey, vaqueros con botines, vestido de cóctel con tacones...) suben la nota;
 *       las que suelen quedar mal (chaqueta de traje suelta con chinos, botas altas con pantalón de traje...) la bajan.</li>
 * </ul>
 * Las reglas son por categoría, no por la formalidad que el usuario haya puesto, así que siguen valiendo aunque
 * la edite.
 */
public final class FashionRules {

    private FashionRules() {}

    public record Pairing(double score, String reason) {}

    // ------------------------------------------------------------------ grupos de categorías

    /** Prendas de invierno: no van con prendas de pleno verano. */
    static final Set<String> WINTER = Set.of("PUFFER_JACKET", "PARKA", "WOOL_COAT", "BEANIE", "SCARF", "TALL_BOOTS");
    /** Prendas de pleno verano. */
    static final Set<String> SUMMER = Set.of("SANDALS", "SHORTS");
    /** Ropa de deporte: solo va con otras piezas deportivas o muy informales. */
    static final Set<String> SPORT = Set.of("SPORTS_TOP", "RUNNING_SHOES");
    /** Prendas de sastrería y de vestir. */
    static final Set<String> TAILORING = Set.of("SUIT_JACKET", "TAILORED_TROUSERS", "VEST", "OXFORD_SHOES", "TIE");
    /** Prendas de noche y de evento. */
    static final Set<String> EVENING = Set.of("COCKTAIL_DRESS", "EVENING_GOWN", "CLUTCH");
    /** Prendas muy informales de chándal o sudadera. */
    static final Set<String> LOUNGE = Set.of("HOODIE", "SWEATSHIRT", "JOGGERS", "LEGGINGS");
    /** Partes de arriba sin cuello de camisa (no admiten corbata). */
    static final Set<String> NO_COLLAR = Set.of("TSHIRT", "LONGSLEEVE_TSHIRT", "POLO", "BLOUSE", "TANK_TOP",
            "CROP_TOP", "SPORTS_TOP", "CASUAL_DRESS", "COCKTAIL_DRESS", "EVENING_GOWN", "JUMPSUIT", "HOODIE", "SWEATSHIRT");
    /** Prendas técnicas o muy casuales de abrigo. */
    static final Set<String> SPORTY_OUTERWEAR = Set.of("PUFFER_JACKET", "PARKA", "RAINCOAT", "BOMBER_JACKET");

    // ------------------------------------------------------------------ combinaciones imposibles

    private static final Map<String, Set<String>> NEVER = new HashMap<>();

    static {
        never(SUMMER, WINTER);                                                   // chanclas o bermudas con plumas
        never(Set.of("SPORTS_TOP"), Set.of("SHIRT", "TAILORED_TROUSERS", "CHINOS", "SKIRT_MIDI", "BLAZER", "SUIT_JACKET",
                "TRENCH_COAT", "WOOL_COAT", "VEST", "CARDIGAN", "LOAFERS", "OXFORD_SHOES", "HIGH_HEELS", "BALLET_FLATS",
                "CHELSEA_BOOTS", "ANKLE_BOOTS", "TALL_BOOTS", "TIE", "CLUTCH", "HANDBAG"));
        never(Set.of("RUNNING_SHOES"), Set.of("SHIRT", "BLOUSE", "TAILORED_TROUSERS", "CHINOS", "SKIRT_MINI", "SKIRT_MIDI",
                "CASUAL_DRESS", "COCKTAIL_DRESS", "EVENING_GOWN", "JUMPSUIT", "BLAZER", "SUIT_JACKET", "TRENCH_COAT",
                "WOOL_COAT", "VEST", "TIE", "CLUTCH", "HANDBAG"));
        // La corbata necesita camisa (y no pega con nada deportivo ni de verano)
        never(Set.of("TIE"), NO_COLLAR);
        never(Set.of("TIE"), Set.of("SHORTS", "JOGGERS", "LEGGINGS", "CARGO_PANTS", "SANDALS", "SNEAKERS", "CAP", "BEANIE",
                "BACKPACK", "PUFFER_JACKET", "PARKA", "RAINCOAT", "BOMBER_JACKET", "DENIM_JACKET", "OVERSHIRT"));
        // El traje no se mezcla con chándal, playa ni ropa técnica
        never(Set.of("SUIT_JACKET", "VEST"), Set.of("SHORTS", "JOGGERS", "LEGGINGS", "CARGO_PANTS", "HOODIE", "SWEATSHIRT",
                "TANK_TOP", "CROP_TOP", "SANDALS", "CAP", "BEANIE"));
        never(Set.of("OXFORD_SHOES"), Set.of("SHORTS", "JOGGERS", "LEGGINGS", "CARGO_PANTS", "HOODIE", "SWEATSHIRT",
                "TANK_TOP", "CROP_TOP", "SKIRT_MINI", "CASUAL_DRESS", "CAP", "BEANIE", "PUFFER_JACKET", "RAINCOAT"));
        never(Set.of("SUIT_JACKET"), Set.of("JEANS", "PUFFER_JACKET", "PARKA", "BOMBER_JACKET", "DENIM_JACKET", "LEATHER_JACKET"));
        // Ropa de noche: nada de chándal, gorras, mochilas ni chaquetas técnicas
        never(Set.of("COCKTAIL_DRESS", "EVENING_GOWN"), Set.of("HOODIE", "SWEATSHIRT", "OVERSHIRT", "CAP", "BEANIE",
                "BACKPACK", "TOTE_BAG", "PUFFER_JACKET", "PARKA", "RAINCOAT", "BOMBER_JACKET"));
        never(Set.of("EVENING_GOWN"), Set.of("SNEAKERS", "SANDALS", "DENIM_JACKET", "LEATHER_JACKET", "CROSSBODY_BAG",
                "CARDIGAN", "SWEATER"));
        never(Set.of("CLUTCH"), Set.of("HOODIE", "SWEATSHIRT", "JOGGERS", "LEGGINGS", "SHORTS", "CARGO_PANTS", "CAP",
                "BEANIE", "PUFFER_JACKET", "PARKA", "RAINCOAT"));
        never(Set.of("HIGH_HEELS"), Set.of("JOGGERS", "LEGGINGS", "HOODIE", "SWEATSHIRT", "CAP", "BACKPACK", "PUFFER_JACKET",
                "PARKA", "RAINCOAT"));
        never(Set.of("CAP"), Set.of("BLAZER", "TRENCH_COAT", "WOOL_COAT", "BLOUSE", "TAILORED_TROUSERS",
                "LOAFERS", "BALLET_FLATS", "HANDBAG"));
        // El cinturón necesita trabillas: no va con chándal ni mallas
        never(Set.of("BELT"), Set.of("JOGGERS", "LEGGINGS", "SPORTS_TOP"));
        // Una sudadera con capucha debajo de una prenda de sastrería o de un abrigo de vestir
        never(Set.of("HOODIE", "SWEATSHIRT"), Set.of("TAILORED_TROUSERS", "TRENCH_COAT", "LOAFERS", "HANDBAG"));
    }

    private static void never(Set<String> a, Set<String> b) {
        for (String x : a) {
            for (String y : b) {
                if (x.equals(y)) continue;
                NEVER.computeIfAbsent(x, k -> new HashSet<>()).add(y);
                NEVER.computeIfAbsent(y, k -> new HashSet<>()).add(x);
            }
        }
    }

    static boolean never(String a, String b) {
        return NEVER.getOrDefault(a, Set.of()).contains(b);
    }

    /** false si dos prendas del outfit forman una combinación que no tiene sentido. */
    public static boolean allowed(List<Item> items) {
        for (int i = 0; i < items.size(); i++) {
            for (int j = i + 1; j < items.size(); j++) {
                if (never(items.get(i).categoryCode(), items.get(j).categoryCode())) return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ combinaciones clásicas y desaconsejadas

    /** Afinidad de cada par de categorías: +1 combinación clásica, negativo si se suele desaconsejar. */
    private static final Map<String, Double> AFFINITY = new HashMap<>();

    static {
        // Partes de arriba
        good("SHIRT", "TAILORED_TROUSERS", "CHINOS", "JEANS", "SKIRT_MIDI", "SWEATER", "VEST", "BLAZER",
                "SUIT_JACKET", "TRENCH_COAT", "WOOL_COAT", "TIE", "LOAFERS", "OXFORD_SHOES", "BELT", "WATCH");
        good("TSHIRT", "JEANS", "SHORTS", "CHINOS", "SKIRT_MINI", "BLAZER", "LEATHER_JACKET", "DENIM_JACKET",
                "BOMBER_JACKET", "OVERSHIRT", "CARDIGAN", "SNEAKERS", "CAP");
        good("LONGSLEEVE_TSHIRT", "JEANS", "CARGO_PANTS", "OVERSHIRT", "PARKA", "SNEAKERS");
        good("POLO", "CHINOS", "SHORTS", "JEANS", "LOAFERS", "SNEAKERS", "BLAZER");
        good("BLOUSE", "TAILORED_TROUSERS", "SKIRT_MIDI", "JEANS", "BLAZER", "TRENCH_COAT", "BALLET_FLATS",
                "HIGH_HEELS", "HANDBAG", "JEWELRY");
        good("TANK_TOP", "SHORTS", "JEANS", "SKIRT_MINI", "SANDALS", "OVERSHIRT", "SUNGLASSES");
        good("CROP_TOP", "JEANS", "SKIRT_MIDI", "CARGO_PANTS", "SNEAKERS");
        good("SPORTS_TOP", "LEGGINGS", "JOGGERS", "SHORTS", "RUNNING_SHOES", "HOODIE", "SWEATSHIRT", "BACKPACK", "CAP");
        // Capas intermedias
        good("SWEATER", "JEANS", "CHINOS", "TAILORED_TROUSERS", "SKIRT_MIDI", "WOOL_COAT", "TRENCH_COAT",
                "CHELSEA_BOOTS", "LOAFERS", "SCARF");
        good("CARDIGAN", "CASUAL_DRESS", "SKIRT_MIDI", "JEANS", "BALLET_FLATS");
        good("HOODIE", "JOGGERS", "JEANS", "CARGO_PANTS", "SNEAKERS", "BOMBER_JACKET", "PUFFER_JACKET", "BACKPACK", "CAP");
        good("SWEATSHIRT", "JEANS", "JOGGERS", "SNEAKERS", "BOMBER_JACKET");
        good("VEST", "TAILORED_TROUSERS", "OXFORD_SHOES", "SUIT_JACKET");
        good("OVERSHIRT", "JEANS", "CHINOS", "CHELSEA_BOOTS");
        // Partes de abajo
        good("JEANS", "SNEAKERS", "CHELSEA_BOOTS", "ANKLE_BOOTS", "LOAFERS", "LEATHER_JACKET", "BLAZER",
                "BOMBER_JACKET", "TRENCH_COAT", "BELT");
        good("CHINOS", "LOAFERS", "SNEAKERS", "CHELSEA_BOOTS", "BLAZER", "TRENCH_COAT", "BELT");
        good("TAILORED_TROUSERS", "LOAFERS", "OXFORD_SHOES", "HIGH_HEELS", "SUIT_JACKET", "BLAZER", "WOOL_COAT", "BELT");
        good("JOGGERS", "SNEAKERS", "RUNNING_SHOES", "PUFFER_JACKET");
        good("CARGO_PANTS", "SNEAKERS", "BOMBER_JACKET", "PARKA");
        good("SHORTS", "SANDALS", "SNEAKERS", "SUNGLASSES");
        good("SKIRT_MINI", "TALL_BOOTS", "ANKLE_BOOTS", "SNEAKERS", "LEATHER_JACKET", "DENIM_JACKET");
        good("SKIRT_MIDI", "ANKLE_BOOTS", "TALL_BOOTS", "BALLET_FLATS", "HIGH_HEELS", "TRENCH_COAT", "WOOL_COAT");
        good("LEGGINGS", "RUNNING_SHOES", "SNEAKERS");
        // Piezas únicas
        good("CASUAL_DRESS", "SNEAKERS", "SANDALS", "BALLET_FLATS", "ANKLE_BOOTS", "DENIM_JACKET", "LEATHER_JACKET",
                "CROSSBODY_BAG", "BELT", "SUNGLASSES");
        good("COCKTAIL_DRESS", "HIGH_HEELS", "CLUTCH", "BLAZER", "JEWELRY");
        good("EVENING_GOWN", "HIGH_HEELS", "CLUTCH", "WOOL_COAT", "JEWELRY");
        good("JUMPSUIT", "HIGH_HEELS", "SANDALS", "BLAZER", "BELT");
        // Abrigos y complementos
        good("SUIT_JACKET", "OXFORD_SHOES", "LOAFERS", "TIE");
        good("WOOL_COAT", "SCARF", "CHELSEA_BOOTS", "TALL_BOOTS", "HANDBAG");
        good("TRENCH_COAT", "ANKLE_BOOTS", "LOAFERS", "HANDBAG");
        good("PARKA", "BEANIE", "CHELSEA_BOOTS");
        good("PUFFER_JACKET", "BEANIE", "SNEAKERS");
        good("LEATHER_JACKET", "CHELSEA_BOOTS", "ANKLE_BOOTS");

        // Desaconsejadas (se pueden llevar, pero los estilistas no suelen recomendarlas)
        bad(-1.0, "SUIT_JACKET", "CHINOS", "CARGO_PANTS", "SKIRT_MINI", "SNEAKERS");   // chaqueta de traje «huérfana»
        bad(-0.8, "TALL_BOOTS", "TAILORED_TROUSERS", "CHINOS", "SHORTS");
        bad(-0.8, "RUNNING_SHOES", "JEANS", "CARGO_PANTS", "LEATHER_JACKET");
        bad(-0.6, "CHELSEA_BOOTS", "SHORTS");
        bad(-0.6, "LOAFERS", "JOGGERS", "LEGGINGS");
        bad(-0.6, "SHIRT", "JOGGERS", "LEGGINGS");
        bad(-0.6, "HOODIE", "BLAZER", "WOOL_COAT");
        bad(-0.5, "BACKPACK", "BLAZER", "WOOL_COAT", "TRENCH_COAT", "HIGH_HEELS");
        bad(-0.5, "SANDALS", "TAILORED_TROUSERS", "BLAZER");
        bad(-0.5, "BEANIE", "BLAZER", "TRENCH_COAT");
    }

    private static void good(String a, String... others) {
        for (String b : others) AFFINITY.put(key(a, b), 1.0);
    }

    private static void bad(double value, String a, String... others) {
        for (String b : others) AFFINITY.put(key(a, b), value);
    }

    private static String key(String a, String b) {
        return a.compareTo(b) < 0 ? a + "+" + b : b + "+" + a;
    }

    static double affinity(String a, String b) {
        return AFFINITY.getOrDefault(key(a, b), 0.0);
    }

    /**
     * Criterio «Combinación» (0-1). Parte de 0,6 (nada especial), sube 0,15 por cada pareja clásica
     * (como mucho 3) y baja 0,3 por cada pareja desaconsejada (proporcional a lo desaconsejada que sea).
     * Casos especiales:
     * <ul>
     *   <li>Chaqueta de traje y pantalón de traje del mismo color: traje completo (1,0).</li>
     *   <li>Chaqueta vaquera con vaqueros del mismo color («todo vaquero» sin contraste): desaconsejado.</li>
     * </ul>
     * El motivo es la pareja clásica más visible (la primera de arriba a abajo).
     */
    public static Pairing pairing(List<Item> items) {
        Item suitJacket = find(items, "SUIT_JACKET"), suitTrousers = find(items, "TAILORED_TROUSERS");
        boolean fullSuit = suitJacket != null && suitTrousers != null
                && suitJacket.colorCode() != null && suitJacket.colorCode().equals(suitTrousers.colorCode());
        Item denimJacket = find(items, "DENIM_JACKET"), jeans = find(items, "JEANS");
        boolean doubleDenimSameWash = denimJacket != null && jeans != null
                && denimJacket.colorCode() != null && denimJacket.colorCode().equals(jeans.colorCode());

        double good = 0, bad = 0;
        String reason = null;
        for (int i = 0; i < items.size(); i++) {
            for (int j = i + 1; j < items.size(); j++) {
                String a = items.get(i).categoryCode(), b = items.get(j).categoryCode();
                double v = affinity(a, b);
                if (v > 0) {
                    good += v;
                    if (reason == null) reason = "pairing.classic:" + a + "+" + b;
                } else if (v < 0) {
                    bad -= v;
                }
            }
        }
        if (doubleDenimSameWash) bad += 1;
        if (fullSuit) return new Pairing(1.0, "pairing.suit");
        double score = 0.6 + 0.15 * Math.min(3, good) - 0.3 * bad;
        return new Pairing(Math.max(0, Math.min(1, score)), reason);
    }

    private static Item find(List<Item> items, String category) {
        return items.stream().filter(i -> category.equals(i.categoryCode())).findFirst().orElse(null);
    }
}
