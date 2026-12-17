package com.outfitario.recommendation;

import com.outfitario.catalog.Slot;
import com.outfitario.wardrobe.Season;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Motor de outfits (capítulo 7 de la documentación). Java puro: no depende de Spring ni de la base de datos,
 * así que se prueba con tests unitarios rápidos.
 *
 * <ol>
 *   <li>Filtra las prendas por temporada (o temperatura), formalidad de la ocasión y uso reciente.</li>
 *   <li>Construye los outfits hueco a hueco con búsqueda en haz (beam search, K = 50).</li>
 *   <li>Descarta las combinaciones que incumplen las reglas de estilismo, incluidas las parejas de prendas
 *       que no tienen sentido juntas ({@link FashionRules}).</li>
 *   <li>Puntúa con 8 criterios ponderados y añade complementos solo si suben la nota.</li>
 *   <li>Elige los N mejores diversificando con MMR (λ = 0,7) y redacta los motivos.</li>
 * </ol>
 */
public final class OutfitEngine {

    public static final String VERSION = "engine-1.1";
    static final int BEAM_WIDTH = 50;
    static final double MMR_LAMBDA = 0.7;
    static final double GOOD_SCORE = 60;

    /** Pesos de los criterios (suman 1). */
    static final double W_COLOR = 0.22, W_TASTE = 0.18, W_FORMALITY = 0.14, W_STYLE = 0.12, W_PAIRING = 0.12,
            W_PATTERN = 0.08, W_WEATHER = 0.10, W_ROTATION = 0.04;

    /** Familias de estilos que combinan entre sí (un estilo puede estar en varias). */
    static final List<Set<String>> STYLE_FAMILIES = List.of(
            Set.of("CASUAL", "STREETWEAR", "ATHLEISURE"),
            Set.of("SMART_CASUAL", "CLASSIC", "BUSINESS", "PREPPY", "MINIMALIST"),
            Set.of("FORMAL", "BUSINESS"),
            Set.of("BOHEMIAN", "ROMANTIC", "VINTAGE"),
            Set.of("ROCK", "STREETWEAR"));

    private static final Set<Slot> ACCESSORY_SLOTS = EnumSet.of(Slot.BAG, Slot.HEADWEAR, Slot.ACCESSORY);
    private static final Set<Slot> LAYER_SLOTS = EnumSet.of(Slot.MIDLAYER, Slot.OUTERWEAR);
    /** Prendas que dejan las piernas o los pies al aire si son muy frescas (pantalón corto, vestido de verano, sandalias). */
    private static final Set<Slot> LEGS_AND_FEET = EnumSet.of(Slot.BOTTOM, Slot.ONE_PIECE, Slot.FOOTWEAR);
    private static final int MAX_ACCESSORIES = 2;

    private OutfitEngine() {}

    /** Una prenda tal y como la ve el motor (apartado 7.2). El color es el principal de la prenda. */
    public record Item(long id, Slot slot, String categoryCode, int formality, int warmth,
                       String colorCode, String colorHex, boolean neutral,
                       int patternBoldness, String patternCode,
                       Set<String> styles, Set<Season> seasons, LocalDate lastWornOn) {}

    public record Occasion(String code, int minFormality, int maxFormality) {}

    /**
     * @param temperatureC   null si no se conoce el tiempo (se usa la temporada)
     * @param pinned         prendas que deben aparecer sí o sí (outfit «con esta prenda» y modo tienda)
     * @param excludedHashes combinaciones rechazadas en los últimos 30 días
     * @param preferences    pesos aprendidos «TIPO|clave» → peso (vacío si no hay consentimiento)
     */
    public record Request(Occasion occasion, Season season, Double temperatureC, LocalDate today,
                          Set<Long> pinned, Set<String> excludedHashes, Map<String, Double> preferences, int count) {}

    public record Candidate(List<Item> items, double score, Map<String, Double> breakdown,
                            List<String> reasons, String combinationHash) {}

    /** missing: huecos imprescindibles sin prendas · lowScores: ningún outfit llega a 60 puntos. */
    public record Result(List<Candidate> outfits, List<Slot> missing, boolean lowScores) {}

    // ------------------------------------------------------------------ generación

    public static Result generate(List<Item> wardrobe, Request req) {
        Map<Slot, List<Item>> pool = pool(wardrobe, req);

        List<Slot> missing = new ArrayList<>();
        boolean twoPieces = !get(pool, Slot.TOP).isEmpty() && !get(pool, Slot.BOTTOM).isEmpty();
        if (!twoPieces && get(pool, Slot.ONE_PIECE).isEmpty()) {
            if (get(pool, Slot.TOP).isEmpty()) missing.add(Slot.TOP);
            if (get(pool, Slot.BOTTOM).isEmpty()) missing.add(Slot.BOTTOM);
        }
        if (get(pool, Slot.FOOTWEAR).isEmpty()) missing.add(Slot.FOOTWEAR);
        Set<Slot> pinnedSlots = wardrobe.stream().filter(i -> req.pinned().contains(i.id()))
                .map(Item::slot).collect(Collectors.toCollection(() -> EnumSet.noneOf(Slot.class)));
        // Una parte de arriba fijada necesita una de abajo (y al revés)
        if (pinnedSlots.contains(Slot.TOP) && get(pool, Slot.BOTTOM).isEmpty()) missing.add(Slot.BOTTOM);
        if (pinnedSlots.contains(Slot.BOTTOM) && get(pool, Slot.TOP).isEmpty()) missing.add(Slot.TOP);
        if (!missing.isEmpty()) {
            return new Result(List.of(), missing.stream().distinct().toList(), false);
        }

        Scorer scorer = new Scorer(req);

        // Punto de partida: una parte de arriba (si hay con qué combinarla) o una pieza única
        List<List<Item>> beam = new ArrayList<>();
        boolean onePieceAllowed = !pinnedSlots.contains(Slot.TOP) && !pinnedSlots.contains(Slot.BOTTOM);
        boolean twoPiecesAllowed = !pinnedSlots.contains(Slot.ONE_PIECE) && twoPieces;
        if (twoPiecesAllowed) get(pool, Slot.TOP).forEach(t -> beam.add(List.of(t)));
        if (onePieceAllowed) get(pool, Slot.ONE_PIECE).forEach(o -> beam.add(List.of(o)));

        List<List<Item>> b = expand(beam, get(pool, Slot.BOTTOM), true, o -> has(o, Slot.TOP), req, scorer);
        b = expand(b, get(pool, Slot.FOOTWEAR), true, o -> true, req, scorer);
        b = expand(b, get(pool, Slot.MIDLAYER), pinnedSlots.contains(Slot.MIDLAYER), o -> true, req, scorer);
        boolean cold = req.temperatureC() != null ? req.temperatureC() < 16 : req.season() == Season.WINTER;
        boolean outerRequired = (cold || pinnedSlots.contains(Slot.OUTERWEAR)) && !get(pool, Slot.OUTERWEAR).isEmpty();
        // Sin abrigo fijado, mejor un outfit sin abrigo que ninguno; si está fijado, tiene que salir sí o sí
        b = expand(b, get(pool, Slot.OUTERWEAR), outerRequired, o -> true, req, scorer,
                !pinnedSlots.contains(Slot.OUTERWEAR));

        // Complementos de forma voraz: solo si suben la puntuación (o están fijados)
        Map<String, List<Item>> unique = new LinkedHashMap<>();
        for (List<Item> outfit : b) {
            List<Item> withExtras = addAccessories(outfit, pool, req, scorer);
            String hash = combinationHash(withExtras);
            if (!req.excludedHashes().contains(hash)) {
                unique.putIfAbsent(hash, withExtras);
            }
        }

        List<Candidate> ranked = unique.entrySet().stream()
                .map(e -> scorer.candidate(e.getValue(), e.getKey()))
                .sorted(Comparator.comparingDouble(Candidate::score).reversed())
                .toList();
        List<Candidate> chosen = diversify(ranked, req.count());
        boolean low = !chosen.isEmpty() && chosen.get(0).score() < GOOD_SCORE;
        return new Result(chosen, List.of(), low);
    }

    /** Filtrado previo: temporada/temperatura, formalidad de la ocasión (±1 en complementos) y uso reciente. */
    static Map<Slot, List<Item>> pool(List<Item> wardrobe, Request req) {
        Map<Slot, List<Item>> eligible = new EnumMap<>(Slot.class);
        Map<Slot, List<Item>> recentlyWorn = new EnumMap<>(Slot.class);
        for (Item it : wardrobe) {
            boolean pinned = req.pinned().contains(it.id());
            if (!pinned && !fitsWeather(it, req)) continue;
            if (!pinned && !fitsOccasion(it, req.occasion())) continue;
            boolean recent = it.lastWornOn() != null && !it.lastWornOn().isBefore(req.today().minusDays(1));
            (recent && !pinned ? recentlyWorn : eligible).computeIfAbsent(it.slot(), s -> new ArrayList<>()).add(it);
        }
        // No repetir lo de ayer... salvo que sea lo único que hay para ese hueco
        recentlyWorn.forEach((slot, items) -> eligible.computeIfAbsent(slot, s -> new ArrayList<>(items)));
        // Una prenda fijada ocupa su hueco en exclusiva
        for (Item it : wardrobe) {
            if (req.pinned().contains(it.id()) && it.slot() != Slot.ACCESSORY) {
                eligible.put(it.slot(), new ArrayList<>(List.of(it)));
            }
        }
        return eligible;
    }

    static boolean fitsWeather(Item it, Request req) {
        if (req.temperatureC() != null) {
            double t = req.temperatureC();
            if (t > 26 && it.warmth() >= 4) return false;                                   // nada de abrigos con calor
            return !(t < 14 && it.warmth() <= 1 && LEGS_AND_FEET.contains(it.slot()));     // ni piernas al aire con frío
        }
        return it.seasons().isEmpty() || it.seasons().contains(req.season());
    }

    /**
     * Formalidad dentro del rango de la ocasión. Los complementos admiten ±1. La prenda de abrigo admite
     * un punto <i>por encima</i> (nunca por debajo): un blazer sobre vaqueros es justo la fórmula del
     * smart casual, mientras que un plumas no vale para una boda. La diferencia entre prendas (≤ 2) se
     * sigue comprobando en las reglas eliminatorias.
     */
    public static boolean fitsOccasion(Item it, Occasion o) {
        int below = ACCESSORY_SLOTS.contains(it.slot()) ? 1 : 0;
        int above = ACCESSORY_SLOTS.contains(it.slot()) || it.slot() == Slot.OUTERWEAR ? 1 : 0;
        return it.formality() >= o.minFormality() - below && it.formality() <= o.maxFormality() + above;
    }

    /** Un paso de la búsqueda en haz: añade una prenda del hueco a cada outfit parcial y se queda con los K mejores. */
    private static List<List<Item>> expand(List<List<Item>> beam, List<Item> options, boolean required,
                                           Predicate<List<Item>> appliesTo, Request req, Scorer scorer) {
        return expand(beam, options, required, appliesTo, req, scorer, false);
    }

    /**
     * @param fallback si el hueco es obligatorio pero ninguna opción encaja con un outfit parcial, se conserva
     *                 el outfit sin esa prenda (para el abrigo: mejor un outfit sin abrigo que ninguno)
     */
    private static List<List<Item>> expand(List<List<Item>> beam, List<Item> options, boolean required,
                                           Predicate<List<Item>> appliesTo, Request req, Scorer scorer,
                                           boolean fallback) {
        List<List<Item>> next = new ArrayList<>();
        for (List<Item> partial : beam) {
            if (!appliesTo.test(partial)) {
                next.add(partial);
                continue;
            }
            if (!required || options.isEmpty()) {
                next.add(partial);
            }
            boolean any = false;
            for (Item option : options) {
                List<Item> candidate = with(partial, option);
                if (isValid(candidate, req)) {
                    next.add(candidate);
                    any = true;
                }
            }
            if (required && !any && fallback && !options.isEmpty()) {
                next.add(partial);
            }
        }
        return next.stream()
                .sorted(Comparator.comparingDouble((List<Item> o) -> scorer.total(o)).reversed())
                .limit(BEAM_WIDTH)
                .toList();
    }

    private static List<Item> addAccessories(List<Item> outfit, Map<Slot, List<Item>> pool, Request req, Scorer scorer) {
        List<Item> current = new ArrayList<>(outfit);
        for (Slot slot : List.of(Slot.BAG, Slot.HEADWEAR, Slot.ACCESSORY, Slot.ACCESSORY)) {
            if (slot == Slot.ACCESSORY && count(current, Slot.ACCESSORY) >= MAX_ACCESSORIES) break;
            if (slot != Slot.ACCESSORY && has(current, slot)) continue;
            List<Item> best = current;
            double bestScore = scorer.total(current);
            for (Item option : get(pool, slot)) {
                if (current.contains(option)) continue;
                List<Item> candidate = with(current, option);
                if (!isValid(candidate, req)) continue;
                double s = scorer.total(candidate);
                if (s > bestScore || req.pinned().contains(option.id())) {
                    best = candidate;
                    bestScore = s;
                    if (req.pinned().contains(option.id())) break;
                }
            }
            current = new ArrayList<>(best);
        }
        return current;
    }

    // ------------------------------------------------------------------ reglas eliminatorias (RN-02 a RN-09)

    static boolean isValid(List<Item> items, Request req) {
        int bold = 0, boldnessSum = 0;
        int minF = 5, maxF = 1;
        Set<String> chromatic = new HashSet<>();
        for (Item it : items) {
            if (it.patternBoldness() >= 3) bold++;
            boldnessSum += it.patternBoldness();
            if (isMain(it.slot())) {
                minF = Math.min(minF, it.formality());
                maxF = Math.max(maxF, it.formality());
            }
            if (isChromatic(it)) chromatic.add(it.colorCode());
            if (req.temperatureC() != null && req.temperatureC() > 26 && it.warmth() >= 4
                    && !req.pinned().contains(it.id())) return false;
        }
        return bold <= 1                // como mucho un estampado llamativo
                && boldnessSum <= 3     // y la suma de intensidades no pasa de 3
                && maxF - minF <= 2     // formalidad coherente entre prendas
                && chromatic.size() <= 3
                && FashionRules.allowed(items);   // ni parejas de prendas que no tienen sentido juntas
    }

    static boolean isMain(Slot slot) {
        return !ACCESSORY_SLOTS.contains(slot);
    }

    static boolean isChromatic(Item it) {
        return it.colorHex() != null && !it.neutral() && ColorMath.hsl(it.colorHex()).saturation() >= 0.15;
    }

    // ------------------------------------------------------------------ diversidad (MMR)

    /** En cada paso elige el que maximiza λ·puntuación − (1−λ)·parecido con los ya elegidos (Jaccard). */
    static List<Candidate> diversify(List<Candidate> ranked, int n) {
        List<Candidate> pool = new ArrayList<>(ranked);
        List<Candidate> chosen = new ArrayList<>();
        while (chosen.size() < n && !pool.isEmpty()) {
            Candidate best = null;
            double bestValue = -Double.MAX_VALUE;
            for (Candidate c : pool) {
                double similarity = chosen.stream().mapToDouble(s -> jaccard(c, s)).max().orElse(0);
                double value = MMR_LAMBDA * (c.score() / 100) - (1 - MMR_LAMBDA) * similarity;
                if (value > bestValue) {
                    bestValue = value;
                    best = c;
                }
            }
            chosen.add(best);
            pool.remove(best);
        }
        return chosen;
    }

    static double jaccard(Candidate a, Candidate b) {
        Set<Long> x = a.items().stream().map(Item::id).collect(Collectors.toSet());
        Set<Long> y = b.items().stream().map(Item::id).collect(Collectors.toSet());
        Set<Long> union = new HashSet<>(x);
        union.addAll(y);
        x.retainAll(y);
        return union.isEmpty() ? 0 : (double) x.size() / union.size();
    }

    /** SHA-256 de los ids de prenda ordenados (mismo cálculo que la columna outfits.combination_hash). */
    public static String combinationHash(List<Item> items) {
        String ids = items.stream().map(Item::id).sorted().map(String::valueOf).collect(Collectors.joining(","));
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(ids.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    // ------------------------------------------------------------------ utilidades

    private static List<Item> get(Map<Slot, List<Item>> pool, Slot slot) {
        return pool.getOrDefault(slot, List.of());
    }

    private static boolean has(List<Item> items, Slot slot) {
        return items.stream().anyMatch(i -> i.slot() == slot);
    }

    private static long count(List<Item> items, Slot slot) {
        return items.stream().filter(i -> i.slot() == slot).count();
    }

    private static List<Item> with(List<Item> items, Item extra) {
        List<Item> copy = new ArrayList<>(items);
        copy.add(extra);
        return copy;
    }

    // ------------------------------------------------------------------ puntuación (apartado 7.5)

    /** Calcula los 7 criterios (cada uno entre 0 y 1) y la puntuación final de 0 a 100. */
    static final class Scorer {

        private final Request req;

        Scorer(Request req) {
            this.req = req;
        }

        double total(List<Item> items) {
            return 100 * (W_COLOR * color(items).score()
                    + W_TASTE * taste(items)
                    + W_FORMALITY * formality(items)
                    + W_STYLE * style(items).score()
                    + W_PAIRING * FashionRules.pairing(items).score()
                    + W_PATTERN * pattern(items)
                    + W_WEATHER * weather(items)
                    + W_ROTATION * rotation(items));
        }

        Candidate candidate(List<Item> items, String hash) {
            ColorHarmony.Result color = color(items);
            StyleScore style = style(items);
            FashionRules.Pairing pairing = FashionRules.pairing(items);
            Map<String, Double> breakdown = new LinkedHashMap<>();
            breakdown.put("color", color.score());
            breakdown.put("taste", taste(items));
            breakdown.put("formality", formality(items));
            breakdown.put("style", style.score());
            breakdown.put("pairing", pairing.score());
            breakdown.put("pattern", pattern(items));
            breakdown.put("weather", weather(items));
            breakdown.put("rotation", rotation(items));
            double score = 100 * (W_COLOR * breakdown.get("color") + W_TASTE * breakdown.get("taste")
                    + W_FORMALITY * breakdown.get("formality") + W_STYLE * breakdown.get("style")
                    + W_PAIRING * breakdown.get("pairing")
                    + W_PATTERN * breakdown.get("pattern") + W_WEATHER * breakdown.get("weather")
                    + W_ROTATION * breakdown.get("rotation"));
            List<Item> ordered = items.stream().sorted(Comparator.comparingInt(i -> i.slot().ordinal())).toList();
            return new Candidate(ordered, Math.round(score * 100) / 100.0, breakdown,
                    reasons(items, color, style, pairing, breakdown), hash);
        }

        /** 25 %: armonía del color principal de cada prenda (ColorHarmony, apartado 7.6). */
        ColorHarmony.Result color(List<Item> items) {
            return ColorHarmony.score(items.stream()
                    .filter(i -> i.colorHex() != null)
                    .map(i -> new ColorHarmony.GarmentColor(i.colorCode(), i.colorHex(), i.neutral(), i.slot()))
                    .toList());
        }

        /** 20 %: gustos aprendidos (0,5 si no hay datos). */
        double taste(List<Item> items) {
            return PreferenceModel.affinity(PreferenceModel.features(items), req.preferences());
        }

        /** 15 %: 1 − 0,5·|f̄ − f_objetivo|/4 − 0,5·(f_máx − f_mín)/4 sobre las prendas principales. */
        double formality(List<Item> items) {
            List<Item> main = items.stream().filter(i -> isMain(i.slot())).toList();
            if (main.isEmpty()) return 0.5;
            double mean = main.stream().mapToInt(Item::formality).average().orElse(3);
            int min = main.stream().mapToInt(Item::formality).min().orElse(3);
            int max = main.stream().mapToInt(Item::formality).max().orElse(3);
            double target = (req.occasion().minFormality() + req.occasion().maxFormality()) / 2.0;
            return clamp(1 - 0.5 * Math.abs(mean - target) / 4 - 0.5 * (max - min) / 4.0);
        }

        record StyleScore(double score, String dominant) {}

        /** 15 %: proporción de prendas con el estilo dominante (1) o uno de su familia (0,7). */
        StyleScore style(List<Item> items) {
            List<Item> main = items.stream().filter(i -> isMain(i.slot())).toList();
            Map<String, Long> counts = main.stream().flatMap(i -> i.styles().stream())
                    .collect(Collectors.groupingBy(s -> s, TreeMap::new, Collectors.counting()));
            if (counts.isEmpty()) return new StyleScore(0.5, null);
            String dominant = counts.entrySet().stream()
                    .max(Map.Entry.<String, Long>comparingByValue()
                            .thenComparing(e -> req.preferences().getOrDefault("STYLE|" + e.getKey(), 0.0)))
                    .map(Map.Entry::getKey).orElseThrow();
            double sum = 0;
            for (Item it : main) {
                if (it.styles().isEmpty()) sum += 0.5;
                else if (it.styles().contains(dominant)) sum += 1;
                else if (it.styles().stream().anyMatch(s -> compatible(s, dominant))) sum += 0.7;
            }
            return new StyleScore(sum / main.size(), dominant);
        }

        /** 10 %: todo liso 0,85; un estampado 1,0; dos (uno sutil) 0,75; dos medios 0,4; más, 0,2. */
        double pattern(List<Item> items) {
            List<Integer> patterned = items.stream().map(Item::patternBoldness).filter(b -> b > 0).sorted().toList();
            return switch (patterned.size()) {
                case 0 -> 0.85;
                case 1 -> 1.0;
                case 2 -> patterned.get(0) == 1 ? 0.75 : 0.4;
                default -> 0.2;
            };
        }

        /** 10 %: abrigo del outfit (prenda más abrigada + 0,5 por capa) frente al que pide el tiempo. */
        double weather(List<Item> items) {
            List<Item> main = items.stream().filter(i -> isMain(i.slot())).toList();
            double warmest = main.stream().mapToInt(Item::warmth).max().orElse(1);
            long layers = main.stream().filter(i -> LAYER_SLOTS.contains(i.slot())).count();
            double outfitWarmth = Math.min(5, warmest + 0.5 * layers);
            return clamp(1 - Math.abs(targetWarmth() - outfitWarmth) / 4);
        }

        double targetWarmth() {
            Double t = req.temperatureC();
            if (t == null) {
                return switch (req.season()) {
                    case SUMMER -> 1;
                    case SPRING, AUTUMN -> 3;
                    case WINTER -> 4;
                };
            }
            if (t >= 26) return 1;
            if (t >= 20) return 2;
            if (t >= 14) return 3;
            if (t >= 8) return 4;
            return 5;
        }

        /** 5 %: favorece dar uso a todo el armario (nunca usada = 1; usada hace 14 días o más = 1). */
        double rotation(List<Item> items) {
            return items.stream().mapToDouble(i -> i.lastWornOn() == null ? 1
                    : Math.min(1, ChronoUnit.DAYS.between(i.lastWornOn(), req.today()) / 14.0)).average().orElse(1);
        }

        /** Motivos en forma de claves i18n con parámetros (apartado 7.7). Como mucho 4, empezando por los más fuertes. */
        List<String> reasons(List<Item> items, ColorHarmony.Result color, StyleScore style,
                             FashionRules.Pairing pairing, Map<String, Double> b) {
            List<String> out = new ArrayList<>();
            if (!color.reasons().isEmpty() && b.get("color") >= 0.75) out.add(color.reasons().get(0));
            if (pairing.reason() != null && b.get("pairing") >= 0.75) out.add(pairing.reason());
            if (style.dominant() != null && b.get("style") >= 0.8) out.add("style.coherent:" + style.dominant());
            if (b.get("formality") >= 0.85) out.add("formality.fitsOccasion:" + req.occasion().code());
            boolean layered = items.stream().anyMatch(i -> i.slot() == Slot.OUTERWEAR);
            if (b.get("weather") >= 0.75) {
                if (req.temperatureC() != null) {
                    out.add((layered && req.temperatureC() < 16 ? "weather.layerForCold:" : "weather.temperature:")
                            + Math.round(req.temperatureC()));
                } else {
                    out.add("weather.season:" + req.season());
                }
            }
            items.stream().filter(i -> i.patternBoldness() > 0).findFirst()
                    .filter(i -> b.get("pattern") >= 1)
                    .ifPresent(i -> out.add("pattern.statement:" + i.patternCode()));
            if (b.get("taste") >= 0.6) out.add("taste.matches");
            // Una prenda principal que no se pone desde hace más de un mes: buena ocasión para recuperarla
            items.stream()
                    .filter(i -> isMain(i.slot()) && i.lastWornOn() != null
                            && ChronoUnit.DAYS.between(i.lastWornOn(), req.today()) > 30)
                    .findFirst()
                    .ifPresent(i -> out.add("rotation.forgotten:" + i.categoryCode()));
            return out.size() > 4 ? out.subList(0, 4) : out;
        }

        static boolean compatible(String a, String b) {
            return STYLE_FAMILIES.stream().anyMatch(f -> f.contains(a) && f.contains(b));
        }

        private static double clamp(double v) {
            return Math.max(0, Math.min(1, v));
        }
    }
}
