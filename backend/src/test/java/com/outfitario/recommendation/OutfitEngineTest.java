package com.outfitario.recommendation;

import com.outfitario.catalog.Slot;
import com.outfitario.recommendation.OutfitEngine.Candidate;
import com.outfitario.recommendation.OutfitEngine.Item;
import com.outfitario.recommendation.OutfitEngine.Occasion;
import com.outfitario.recommendation.OutfitEngine.Request;
import com.outfitario.recommendation.OutfitEngine.Result;
import com.outfitario.wardrobe.Season;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Tests unitarios del motor (Java puro, sin Spring ni base de datos). */
class OutfitEngineTest {

    static final LocalDate TODAY = LocalDate.of(2026, 11, 10);
    static final Occasion CASUAL = new Occasion("CASUAL_DAY", 1, 3);
    static final Set<Season> ALL_YEAR = EnumSet.allOf(Season.class);

    // Armario de prueba
    static final Item WHITE_TEE = item(1, Slot.TOP, "TSHIRT", 2, 1, "WHITE", "#FFFFFF", true, 0, "SOLID", "CASUAL", "MINIMALIST");
    static final Item NAVY_TEE = item(2, Slot.TOP, "TSHIRT", 2, 1, "NAVY", "#1F2A44", true, 0, "SOLID", "CASUAL");
    static final Item BURGUNDY_SHIRT = item(3, Slot.TOP, "SHIRT", 3, 2, "BURGUNDY", "#7B1E30", false, 2, "CHECKS", "CASUAL");
    static final Item FLORAL_TOP = item(4, Slot.TOP, "BLOUSE", 3, 1, "PINK", "#F2A6B8", false, 3, "FLORAL", "ROMANTIC");
    static final Item JEANS = item(5, Slot.BOTTOM, "JEANS", 2, 3, "DENIM_BLUE", "#4A6A8A", true, 0, "SOLID", "CASUAL");
    static final Item CHINOS = item(6, Slot.BOTTOM, "CHINOS", 3, 2, "BEIGE", "#D8C3A5", true, 0, "SOLID", "SMART_CASUAL");
    static final Item FLORAL_SKIRT = item(7, Slot.BOTTOM, "SKIRT_MIDI", 3, 2, "PINK", "#F2A6B8", false, 3, "FLORAL", "ROMANTIC");
    static final Item SNEAKERS = item(8, Slot.FOOTWEAR, "SNEAKERS", 2, 3, "WHITE", "#FFFFFF", true, 0, "SOLID", "CASUAL");
    static final Item BOOTS = item(9, Slot.FOOTWEAR, "CHELSEA_BOOTS", 3, 4, "BROWN", "#6B4423", true, 0, "SOLID", "SMART_CASUAL");
    static final Item COAT = item(10, Slot.OUTERWEAR, "WOOL_COAT", 3, 5, "CAMEL", "#C19A6B", true, 0, "SOLID", "CLASSIC");
    static final Item SUIT_TROUSERS = item(11, Slot.BOTTOM, "TAILORED_TROUSERS", 5, 2, "BLACK", "#1C1C1C", true, 0, "SOLID", "FORMAL");

    static final List<Item> WARDROBE = List.of(WHITE_TEE, NAVY_TEE, BURGUNDY_SHIRT, FLORAL_TOP, JEANS, CHINOS,
            FLORAL_SKIRT, SNEAKERS, BOOTS, COAT, SUIT_TROUSERS);

    @Test
    void cadaOutfitTieneArribaAbajoYCalzado() {
        Result result = OutfitEngine.generate(WARDROBE, request(null));

        assertThat(result.missing()).isEmpty();
        assertThat(result.outfits()).hasSize(5);
        for (Candidate c : result.outfits()) {
            assertThat(slots(c)).contains(Slot.TOP, Slot.BOTTOM, Slot.FOOTWEAR);
            assertThat(c.items().stream().filter(i -> i.slot() == Slot.FOOTWEAR)).hasSize(1);
            assertThat(c.score()).isBetween(0.0, 100.0);
            assertThat(c.reasons()).isNotEmpty().hasSizeLessThanOrEqualTo(4);
        }
    }

    @Test
    void nuncaJuntaDosEstampadosLlamativos() {
        Result result = OutfitEngine.generate(WARDROBE, request(null, 10));

        assertThat(result.outfits()).noneMatch(c -> c.items().containsAll(List.of(FLORAL_TOP, FLORAL_SKIRT)));
    }

    @Test
    void respetaLaFormalidadDeLaOcasion() {
        Result result = OutfitEngine.generate(WARDROBE, request(null, 10));

        // El pantalón de traje (formalidad 5) no encaja en un plan informal (1-3)
        assertThat(result.outfits()).noneMatch(c -> c.items().contains(SUIT_TROUSERS));
    }

    @Test
    void avisaDeQueFaltaCalzado() {
        Result result = OutfitEngine.generate(List.of(WHITE_TEE, JEANS), request(null));

        assertThat(result.outfits()).isEmpty();
        assertThat(result.missing()).containsExactly(Slot.FOOTWEAR);
    }

    @Test
    void conFrioAñadeUnaPrendaDeAbrigoYConCalorLaQuita() {
        Item shorts = item(13, Slot.BOTTOM, "SHORTS", 1, 1, "NAVY", "#1F2A44", true, 0, "SOLID", "CASUAL");
        List<Item> wardrobe = new java.util.ArrayList<>(WARDROBE);
        wardrobe.add(shorts);
        assertThat(OutfitEngine.generate(wardrobe, request(5.0, 10)).outfits())
                .isNotEmpty()
                .allMatch(c -> c.items().contains(COAT))
                .noneMatch(c -> c.items().contains(shorts));   // nada de pantalón corto a 5 °C
        assertThat(OutfitEngine.generate(WARDROBE, request(30.0)).outfits())
                .noneMatch(c -> c.items().stream().anyMatch(i -> i.warmth() >= 4));
    }

    @Test
    void unaPrendaFijadaApareceEnTodosLosOutfits() {
        Request base = request(null);
        Request pinned = new Request(base.occasion(), base.season(), null, TODAY, Set.of(CHINOS.id()),
                Set.of(), Map.of(), 5);

        Result result = OutfitEngine.generate(WARDROBE, pinned);

        assertThat(result.outfits()).isNotEmpty().allMatch(c -> c.items().contains(CHINOS));
    }

    @Test
    void losCincoOutfitsSonVariados() {
        Result result = OutfitEngine.generate(WARDROBE, request(null));

        // MMR: no salen cinco variaciones de la misma parte de arriba
        long distinctTops = result.outfits().stream()
                .map(c -> c.items().stream().filter(i -> i.slot() == Slot.TOP).findFirst().orElseThrow())
                .distinct().count();
        assertThat(distinctTops).isGreaterThanOrEqualTo(3);
    }

    @Test
    void unaCombinacionRechazadaNoSeVuelveAProponer() {
        Candidate first = OutfitEngine.generate(WARDROBE, request(null)).outfits().get(0);
        Request base = request(null);
        Request withRejection = new Request(base.occasion(), base.season(), null, TODAY, Set.of(),
                Set.of(first.combinationHash()), Map.of(), 5);

        assertThat(OutfitEngine.generate(WARDROBE, withRejection).outfits())
                .noneMatch(c -> c.combinationHash().equals(first.combinationHash()));
    }

    @Test
    void laPrendaDeAyerNoSeRepiteSiHayAlternativa() {
        Item wornYesterday = item(12, Slot.TOP, "TSHIRT", 2, 1, "GREY", "#8C8C8C", true, 0, "SOLID", "CASUAL");
        wornYesterday = new Item(wornYesterday.id(), wornYesterday.slot(), wornYesterday.categoryCode(), 2, 1,
                "GREY", "#8C8C8C", true, 0, "SOLID", Set.of("CASUAL"), ALL_YEAR, TODAY.minusDays(1));
        List<Item> wardrobe = List.of(wornYesterday, WHITE_TEE, JEANS, SNEAKERS);

        Item finalWorn = wornYesterday;
        assertThat(OutfitEngine.generate(wardrobe, request(null)).outfits()).noneMatch(c -> c.items().contains(finalWorn));
    }

    /**
     * Prueba del aprendizaje (objetivo OE3 de la documentación): tras 10 «no me gusta» por los colores en outfits
     * con el granate, un outfit con ese color debe bajar por debajo de uno equivalente sin él.
     */
    @Test
    void trasDiezNoMeGustaPorElColorEseColorBajaEnElRanking() {
        OutfitEngine.Scorer before = new OutfitEngine.Scorer(request(null));
        // Misma prenda y mismo estampado: solo cambia el color, para aislar su efecto
        Item burgundyTee = item(12, Slot.TOP, "TSHIRT", 2, 1, "BURGUNDY", "#7B1E30", false, 0, "SOLID", "CASUAL");
        List<Item> withBurgundy = List.of(burgundyTee, JEANS, SNEAKERS);
        List<Item> withNavy = List.of(NAVY_TEE, JEANS, SNEAKERS);
        assertThat(before.total(withBurgundy)).isGreaterThan(before.total(withNavy));   // de partida, el acento suma

        Map<String, Double> weights = new HashMap<>();
        for (int i = 0; i < 10; i++) {
            for (PreferenceModel.Feature f : PreferenceModel.features(withBurgundy)) {
                double w = PreferenceModel.update(weights.getOrDefault(f.id(), 0.0), PreferenceModel.Signal.DISLIKE,
                        f.type(), PreferenceModel.focus("COLORS", f.type()));
                weights.put(f.id(), w);
            }
        }
        Request base = request(null);
        OutfitEngine.Scorer after = new OutfitEngine.Scorer(new Request(base.occasion(), base.season(), null, TODAY,
                Set.of(), Set.of(), weights, 5));

        assertThat(weights.get("COLOR|BURGUNDY")).isLessThan(-1);
        assertThat(after.total(withBurgundy)).isLessThan(after.total(withNavy));
    }

    @Test
    void elHashDeLaCombinacionNoDependeDelOrden() {
        assertThat(OutfitEngine.combinationHash(List.of(WHITE_TEE, JEANS, SNEAKERS)))
                .isEqualTo(OutfitEngine.combinationHash(List.of(SNEAKERS, WHITE_TEE, JEANS)))
                .hasSize(64);
    }

    // ------------------------------------------------------------------

    @Test
    void elAbrigoPuedeSerUnPuntoMasFormalQueLaOcasionPeroNoMenos() {
        Occasion workCasual = new Occasion("WORK_CASUAL", 2, 4);
        Item blazer = item(20, Slot.OUTERWEAR, "BLAZER", 5, 3, "CHARCOAL", "#3E3E42", true, 0, "SOLID", "SMART_CASUAL");
        Item puffer = item(21, Slot.OUTERWEAR, "PUFFER_JACKET", 1, 5, "BLACK", "#1C1C1C", true, 0, "SOLID", "CASUAL");
        assertThat(OutfitEngine.fitsOccasion(blazer, workCasual)).isTrue();
        assertThat(OutfitEngine.fitsOccasion(puffer, workCasual)).isFalse();
        // Una prenda principal de 5 sigue sin valer para una ocasión de 2 a 4
        assertThat(OutfitEngine.fitsOccasion(SUIT_TROUSERS, workCasual)).isFalse();

        // Con frío, el blazer de 5 aparece en «Trabajo casual» (vaqueros + blazer)
        Item polo = item(22, Slot.TOP, "POLO", 4, 1, "NAVY", "#1F2A44", true, 0, "SOLID", "SMART_CASUAL");
        Item jeans = item(23, Slot.BOTTOM, "JEANS", 3, 3, "BLACK", "#1C1C1C", true, 0, "SOLID", "SMART_CASUAL");
        Item sneakers = item(24, Slot.FOOTWEAR, "SNEAKERS", 3, 3, "WHITE", "#FFFFFF", true, 0, "SOLID", "CASUAL");
        Result r = OutfitEngine.generate(List.of(polo, jeans, sneakers, blazer),
                new Request(workCasual, Season.WINTER, null, TODAY, Set.of(), Set.of(), Map.of(), 3));
        assertThat(r.outfits()).isNotEmpty();
        assertThat(r.outfits().get(0).items()).contains(blazer);
    }

    @Test
    void conFrioSiNingunAbrigoEncajaElOutfitSaleSinAbrigo() {
        // El único abrigo es de 4 y la camiseta de 1: la diferencia (3) no se permite, pero el outfit no se pierde
        Item tee = item(30, Slot.TOP, "TSHIRT", 1, 1, "WHITE", "#FFFFFF", true, 0, "SOLID", "CASUAL");
        Item shorts = item(31, Slot.BOTTOM, "JOGGERS", 1, 3, "GREY", "#8C8C8C", true, 0, "SOLID", "CASUAL");
        Item sneakers = item(32, Slot.FOOTWEAR, "SNEAKERS", 2, 3, "WHITE", "#FFFFFF", true, 0, "SOLID", "CASUAL");
        Item coat = item(33, Slot.OUTERWEAR, "WOOL_COAT", 4, 5, "CAMEL", "#C19A6B", true, 0, "SOLID", "CLASSIC");
        Result r = OutfitEngine.generate(List.of(tee, shorts, sneakers, coat),
                new Request(CASUAL, Season.WINTER, 5.0, TODAY, Set.of(), Set.of(), Map.of(), 3));
        assertThat(r.outfits()).isNotEmpty();
        assertThat(r.outfits().get(0).items()).doesNotContain(coat);
    }

        private static Request request(Double temperature) {
        return request(temperature, 5);
    }

    private static Request request(Double temperature, int count) {
        return new Request(CASUAL, Season.AUTUMN, temperature, TODAY, Set.of(), Set.of(), Map.of(), count);
    }

    private static Set<Slot> slots(Candidate c) {
        EnumSet<Slot> slots = EnumSet.noneOf(Slot.class);
        c.items().forEach(i -> slots.add(i.slot()));
        return slots;
    }

    private static Item item(long id, Slot slot, String category, int formality, int warmth, String color, String hex,
                             boolean neutral, int boldness, String pattern, String... styles) {
        return new Item(id, slot, category, formality, warmth, color, hex, neutral, boldness, pattern,
                Set.of(styles), ALL_YEAR, null);
    }
}
