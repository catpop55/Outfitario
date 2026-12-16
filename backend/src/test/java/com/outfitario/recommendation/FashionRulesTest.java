package com.outfitario.recommendation;

import com.outfitario.catalog.Slot;
import com.outfitario.recommendation.OutfitEngine.Candidate;
import com.outfitario.recommendation.OutfitEngine.Item;
import com.outfitario.recommendation.OutfitEngine.Occasion;
import com.outfitario.recommendation.OutfitEngine.Request;
import com.outfitario.wardrobe.Season;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

/** Reglas de estilismo por tipo de prenda: combinaciones imposibles, clásicas y desaconsejadas. */
class FashionRulesTest {

    private static final AtomicLong IDS = new AtomicLong();

    /** Prenda de una categoría con un color neutro y la formalidad que se indique. */
    static Item g(Slot slot, String category, int formality, int warmth, String color) {
        return new Item(IDS.incrementAndGet(), slot, category, formality, warmth, color, "#1C1C1C", true, 0, "SOLID",
                Set.of(), EnumSet.allOf(Season.class), null);
    }

    static Item g(Slot slot, String category) {
        return g(slot, category, 3, 3, "BLACK");
    }

    @Test
    void laCorbataNecesitaCamisa() {
        assertThat(FashionRules.allowed(List.of(g(Slot.TOP, "SHIRT"), g(Slot.ACCESSORY, "TIE")))).isTrue();
        assertThat(FashionRules.allowed(List.of(g(Slot.TOP, "TSHIRT"), g(Slot.ACCESSORY, "TIE")))).isFalse();
        assertThat(FashionRules.allowed(List.of(g(Slot.TOP, "POLO"), g(Slot.ACCESSORY, "TIE")))).isFalse();
    }

    @Test
    void nadaDeVeranoConPrendasDeInvierno() {
        assertThat(FashionRules.allowed(List.of(g(Slot.FOOTWEAR, "SANDALS"), g(Slot.OUTERWEAR, "PUFFER_JACKET")))).isFalse();
        assertThat(FashionRules.allowed(List.of(g(Slot.BOTTOM, "SHORTS"), g(Slot.ACCESSORY, "SCARF")))).isFalse();
        assertThat(FashionRules.allowed(List.of(g(Slot.BOTTOM, "SHORTS"), g(Slot.FOOTWEAR, "SANDALS")))).isTrue();
    }

    @Test
    void laRopaDeDeporteNoSeMezclaConRopaDeVestirNiDeNoche() {
        assertThat(FashionRules.allowed(List.of(g(Slot.ONE_PIECE, "COCKTAIL_DRESS"), g(Slot.FOOTWEAR, "RUNNING_SHOES")))).isFalse();
        assertThat(FashionRules.allowed(List.of(g(Slot.TOP, "SPORTS_TOP"), g(Slot.OUTERWEAR, "BLAZER")))).isFalse();
        assertThat(FashionRules.allowed(List.of(g(Slot.OUTERWEAR, "SUIT_JACKET"), g(Slot.MIDLAYER, "HOODIE")))).isFalse();
        assertThat(FashionRules.allowed(List.of(g(Slot.TOP, "SPORTS_TOP"), g(Slot.BOTTOM, "LEGGINGS"),
                g(Slot.FOOTWEAR, "RUNNING_SHOES")))).isTrue();
    }

    @Test
    void lasFormulasClasicasSubenLaNotaYDanMotivo() {
        var clasico = FashionRules.pairing(List.of(g(Slot.TOP, "SHIRT"), g(Slot.BOTTOM, "CHINOS"),
                g(Slot.FOOTWEAR, "LOAFERS"), g(Slot.MIDLAYER, "SWEATER")));
        var sinMas = FashionRules.pairing(List.of(g(Slot.TOP, "LONGSLEEVE_TSHIRT"), g(Slot.BOTTOM, "SKIRT_MIDI"),
                g(Slot.FOOTWEAR, "SANDALS")));
        assertThat(clasico.score()).isGreaterThanOrEqualTo(0.9);
        assertThat(clasico.reason()).isEqualTo("pairing.classic:SHIRT+CHINOS");
        assertThat(sinMas.score()).isLessThan(clasico.score());
    }

    @Test
    void trajeCompletoFrenteAChaquetaDeTrajeSuelta() {
        var traje = FashionRules.pairing(List.of(g(Slot.TOP, "SHIRT"), g(Slot.BOTTOM, "TAILORED_TROUSERS", 5, 2, "NAVY"),
                g(Slot.OUTERWEAR, "SUIT_JACKET", 5, 2, "NAVY")));
        var suelta = FashionRules.pairing(List.of(g(Slot.TOP, "SHIRT"), g(Slot.BOTTOM, "CHINOS", 3, 2, "BEIGE"),
                g(Slot.OUTERWEAR, "SUIT_JACKET", 5, 2, "NAVY")));
        assertThat(traje.score()).isEqualTo(1.0);
        assertThat(traje.reason()).isEqualTo("pairing.suit");
        assertThat(suelta.score()).isLessThan(0.6);
    }

    @Test
    void todoVaqueroDelMismoLavadoSeDesaconseja() {
        var mismoLavado = FashionRules.pairing(List.of(g(Slot.BOTTOM, "JEANS", 2, 3, "DENIM_BLUE"),
                g(Slot.OUTERWEAR, "DENIM_JACKET", 2, 3, "DENIM_BLUE")));
        var contraste = FashionRules.pairing(List.of(g(Slot.BOTTOM, "JEANS", 2, 3, "BLACK"),
                g(Slot.OUTERWEAR, "DENIM_JACKET", 2, 3, "DENIM_BLUE")));
        assertThat(mismoLavado.score()).isLessThan(contraste.score());
    }

    @Test
    void elMotorNuncaProponeUnaCombinacionImposible() {
        // Con camiseta y camisa, corbata, sandalias y plumas en el armario: la corbata solo va con la camisa
        // y las sandalias nunca con el plumas.
        List<Item> wardrobe = List.of(
                g(Slot.TOP, "TSHIRT", 3, 1, "WHITE"), g(Slot.TOP, "SHIRT", 3, 2, "WHITE"),
                g(Slot.BOTTOM, "CHINOS", 3, 2, "BEIGE"), g(Slot.BOTTOM, "JEANS", 3, 3, "DENIM_BLUE"),
                g(Slot.FOOTWEAR, "SANDALS", 3, 1, "BROWN"), g(Slot.FOOTWEAR, "LOAFERS", 3, 3, "BROWN"),
                g(Slot.OUTERWEAR, "PUFFER_JACKET", 3, 5, "BLACK"), g(Slot.ACCESSORY, "TIE", 3, 3, "NAVY"));
        Request req = new Request(new Occasion("WORK_CASUAL", 2, 4), Season.WINTER, null, LocalDate.of(2026, 12, 16),
                Set.of(), Set.of(), Map.of(), 10);
        List<Candidate> outfits = OutfitEngine.generate(wardrobe, req).outfits();
        assertThat(outfits).isNotEmpty();
        for (Candidate c : outfits) {
            List<String> cats = c.items().stream().map(Item::categoryCode).toList();
            if (cats.contains("TIE")) assertThat(cats).contains("SHIRT").doesNotContain("TSHIRT");
            assertThat(cats.contains("SANDALS") && cats.contains("PUFFER_JACKET")).isFalse();
        }
    }
}
