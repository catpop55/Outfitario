package com.outfitario.shop;

import com.outfitario.catalog.Category;
import com.outfitario.catalog.Color;
import com.outfitario.insights.InsightsService;
import com.outfitario.wardrobe.Garment;
import com.outfitario.wardrobe.GarmentColor;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

/** ¿Ya tiene el usuario algo igual o parecido? Se compara la mezcla de colores completa, no solo el principal. */
class ShopSimilarityTest {

    static final Category POLO = category(13L, "POLO");
    static final Category TSHIRT = category(11L, "TSHIRT");
    static final Color BLACK = color(1L, "BLACK", "#1C1C1C");
    static final Color CHARCOAL = color(2L, "CHARCOAL", "#3E3E42");
    static final Color NAVY = color(12L, "NAVY", "#1F2A44");
    static final Color BLUE = color(15L, "BLUE", "#2F5DA8");
    static final Color RED = color(24L, "RED", "#C62828");

    @Test
    void laMismaFotoConLosColoresEnOtroOrdenEsCasiIgual() {
        // Caso real: el polo del armario salió «negro 53 % + marino 47 %» y el escaneado «marino 54 % + negro 46 %»
        Garment owned = garment(POLO, BLACK, 53, NAVY, 47);
        Garment scanned = garment(POLO, NAVY, 54, BLACK, 46);

        assertThat(InsightsService.paletteDistance(owned, scanned)).isLessThan(1);
        assertThat(ShopScanService.isSimilar(owned, scanned)).isTrue();
    }

    @Test
    void unPoloNegroFrenteAUnoGrisMarengoEsParecidoPeroNoIgual() {
        Garment black = garment(POLO, BLACK, 100, null, 0);
        Garment charcoal = garment(POLO, CHARCOAL, 100, null, 0);

        assertThat(ShopScanService.isSimilar(black, charcoal)).isFalse();
        assertThat(ShopScanService.isAlike(black, charcoal)).isTrue();
        // Marino frente a azul eléctrico ya son prendas distintas
        assertThat(ShopScanService.isAlike(garment(POLO, NAVY, 100, null, 0), garment(POLO, BLUE, 100, null, 0))).isFalse();
    }

    @Test
    void otroColorUOtraPrendaNoCuentan() {
        Garment navyPolo = garment(POLO, NAVY, 100, null, 0);
        assertThat(ShopScanService.isAlike(navyPolo, garment(POLO, RED, 100, null, 0))).isFalse();
        assertThat(ShopScanService.isAlike(navyPolo, garment(TSHIRT, NAVY, 100, null, 0))).isFalse();
    }

    @Test
    void unColorImportanteAunqueNoSeaElPrincipalCuentaComoDeLaPrenda() {
        // El básico «polo marino» ya lo tiene quien tiene un polo negro y marino
        Garment owned = garment(POLO, BLACK, 53, NAVY, 47);
        assertThat(InsightsService.hasColor(owned, NAVY)).isTrue();
        assertThat(InsightsService.hasColor(garment(POLO, BLACK, 85, NAVY, 15), NAVY)).isFalse();
    }

    private static Garment garment(Category category, Color first, int firstShare, Color second, int secondShare) {
        Garment g = new Garment();
        g.setCategory(category);
        g.getColors().add(share(first, firstShare, true));
        if (second != null) g.getColors().add(share(second, secondShare, false));
        return g;
    }

    private static GarmentColor share(Color color, int percentage, boolean primary) {
        GarmentColor gc = new GarmentColor();
        gc.setColor(color);
        gc.setPercentage(percentage);
        gc.setPrimary(primary);
        return gc;
    }

    private static Category category(long id, String code) {
        Category c = new Category();
        ReflectionTestUtils.setField(c, "id", id);
        ReflectionTestUtils.setField(c, "code", code);
        return c;
    }

    private static Color color(long id, String code, String hex) {
        Color c = new Color();
        ReflectionTestUtils.setField(c, "id", id);
        ReflectionTestUtils.setField(c, "code", code);
        ReflectionTestUtils.setField(c, "hex", hex);
        return c;
    }
}
