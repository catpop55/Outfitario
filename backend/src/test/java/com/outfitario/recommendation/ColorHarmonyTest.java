package com.outfitario.recommendation;

import com.outfitario.catalog.Slot;
import com.outfitario.recommendation.ColorHarmony.GarmentColor;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class ColorHarmonyTest {

    // Colores del catálogo (V2__seed_catalogs.sql)
    static final GarmentColor NAVY = new GarmentColor("NAVY", "#1F2A44", true);
    static final GarmentColor WHITE = new GarmentColor("WHITE", "#FFFFFF", true);
    static final GarmentColor BEIGE = new GarmentColor("BEIGE", "#D8C3A5", true);
    static final GarmentColor LIGHT_BLUE = new GarmentColor("LIGHT_BLUE", "#A9CBE8", false);
    static final GarmentColor BLUE = new GarmentColor("BLUE", "#2F5DA8", false);
    static final GarmentColor TURQUOISE = new GarmentColor("TURQUOISE", "#2BB3B1", false);
    static final GarmentColor ORANGE = new GarmentColor("ORANGE", "#EF7D1A", false);
    static final GarmentColor FUCHSIA = new GarmentColor("FUCHSIA", "#C2185B", false);
    static final GarmentColor GREEN = new GarmentColor("GREEN", "#2E8B57", false);
    static final GarmentColor BLACK = new GarmentColor("BLACK", "#1C1C1C", true);
    static final GarmentColor CHARCOAL = new GarmentColor("CHARCOAL", "#3E3E42", true);
    static final GarmentColor OFF_WHITE = new GarmentColor("OFF_WHITE", "#F3EFE6", true);
    static final GarmentColor RED = new GarmentColor("RED", "#C62828", false);
    static final GarmentColor PINK = new GarmentColor("PINK", "#F2A6B8", false);

    /** El mismo color puesto en un hueco concreto del outfit. */
    static GarmentColor on(Slot slot, GarmentColor c) {
        return new GarmentColor(c.code(), c.hex(), c.neutral(), slot);
    }

    @Test
    void ciede2000CoincideConLosDatosDeReferenciaDeSharma() {
        // Pares 1 y 7 de la tabla de prueba de Sharma, Wu y Dalal (2005)
        assertThat(ColorMath.deltaE2000(new ColorMath.Lab(50, 2.6772, -79.7751), new ColorMath.Lab(50, 0, -82.7485)))
                .isCloseTo(2.0425, within(1e-4));
        assertThat(ColorMath.deltaE2000(new ColorMath.Lab(50, 0, 0), new ColorMath.Lab(50, -1, 2)))
                .isCloseTo(2.3669, within(1e-4));
    }

    @Test
    void conversionALab() {
        ColorMath.Lab white = ColorMath.lab("#FFFFFF");
        assertThat(white.l()).isCloseTo(100, within(0.01));
        assertThat(white.a()).isCloseTo(0, within(0.01));
        assertThat(ColorMath.lab("#000000").l()).isCloseTo(0, within(0.01));
    }

    @Test
    void neutrosConUnAcentoEsLoMasSeguro() {
        var r = ColorHarmony.score(List.of(NAVY, BEIGE, WHITE, LIGHT_BLUE));
        assertThat(r.score()).isEqualTo(1.0);
        assertThat(r.reasons()).containsExactly("color.neutralsWithAccent:LIGHT_BLUE");
    }

    @Test
    void azulesYTurquesaSonAnalogos() {
        var r = ColorHarmony.score(List.of(BLUE, TURQUOISE, WHITE));
        assertThat(r.score()).isGreaterThanOrEqualTo(0.9);
        assertThat(r.reasons().get(0)).startsWith("color.analogous");
    }

    @Test
    void azulYNaranjaSonComplementarios() {
        var r = ColorHarmony.score(List.of(BLUE, ORANGE));
        assertThat(r.reasons().get(0)).startsWith("color.complementary");
        assertThat(r.score()).isCloseTo(0.80, within(0.03));
    }

    @Test
    void tresColoresSaturadosSinRelacionPuntuanBajo() {
        var r = ColorHarmony.score(List.of(FUCHSIA, ORANGE, GREEN));
        assertThat(r.score()).isLessThan(0.6);
        assertThat(r.score()).isLessThan(ColorHarmony.score(List.of(BLUE, TURQUOISE)).score());
    }

    @Test
    void celesteYRosaSonComplementariosNoUnChoque() {
        // 138° en la rueda: antes caía en el hueco entre tríada y complementarios y contaba como choque
        assertThat(ColorHarmony.score(List.of(LIGHT_BLUE, PINK)).reasons().get(0)).startsWith("color.complementary");
    }

    @Test
    void losTonosPastelCombinanMejorQueLosVivos() {
        // Los dos pares son complementarios; el pastel resulta más suave
        double pastel = ColorHarmony.score(List.of(on(Slot.TOP, LIGHT_BLUE), on(Slot.BOTTOM, PINK))).score();
        double vivo = ColorHarmony.score(List.of(on(Slot.TOP, TURQUOISE), on(Slot.BOTTOM, RED))).score();
        assertThat(pastel).isGreaterThan(vivo);
    }

    @Test
    void unChoqueEnUnComplementoPesaMenosQueEnUnaPrendaGrande() {
        // Mismos tres colores; el naranja choca con el fucsia. En el bolso se nota mucho menos que en el pantalón.
        double enBolso = ColorHarmony.score(List.of(on(Slot.TOP, FUCHSIA), on(Slot.BOTTOM, RED), on(Slot.BAG, ORANGE))).score();
        double enPantalon = ColorHarmony.score(List.of(on(Slot.TOP, FUCHSIA), on(Slot.BOTTOM, ORANGE), on(Slot.BAG, RED))).score();
        assertThat(enBolso).isGreaterThan(enPantalon);
    }

    @Test
    void elMotivoPrincipalEsElDelParMasVisible() {
        var r = ColorHarmony.score(List.of(on(Slot.TOP, BLUE), on(Slot.BOTTOM, TURQUOISE), on(Slot.ACCESSORY, ORANGE)));
        assertThat(r.reasons().get(0)).isEqualTo("color.analogous:BLUE+TURQUOISE");
    }

    @Test
    void coloresCasiIgualesPeroDistintosParecenUnError() {
        double igual = ColorHarmony.score(List.of(on(Slot.TOP, WHITE), on(Slot.BOTTOM, WHITE))).score();
        double casi = ColorHarmony.score(List.of(on(Slot.TOP, WHITE), on(Slot.BOTTOM, OFF_WHITE))).score();
        double contraste = ColorHarmony.score(List.of(on(Slot.TOP, WHITE), on(Slot.BOTTOM, NAVY))).score();
        assertThat(casi).isLessThan(igual).isLessThan(contraste + 1e-9);
    }

    @Test
    void todoDelMismoTonoOConContrasteSonIntencionados() {
        var todoNegro = ColorHarmony.score(List.of(on(Slot.TOP, BLACK), on(Slot.BOTTOM, BLACK)));
        var blancoYNegro = ColorHarmony.score(List.of(on(Slot.TOP, WHITE), on(Slot.BOTTOM, BLACK)));
        var negroYMarengo = ColorHarmony.score(List.of(on(Slot.TOP, CHARCOAL), on(Slot.BOTTOM, BLACK)));
        assertThat(todoNegro.reasons()).containsExactly("color.tonal");
        assertThat(todoNegro.score()).isCloseTo(0.90, within(1e-9));
        assertThat(blancoYNegro.reasons()).containsExactly("color.allNeutrals");
        assertThat(blancoYNegro.score()).isCloseTo(0.90, within(1e-9));
        assertThat(negroYMarengo.score()).isLessThan(0.85);
    }

    @Test
    void repetirElColorDeAcentoUneElLook() {
        var r = ColorHarmony.score(List.of(on(Slot.TOP, RED), on(Slot.BOTTOM, NAVY), on(Slot.BAG, RED)));
        assertThat(r.score()).isEqualTo(1.0);
        assertThat(r.reasons()).containsExactly("color.echo:RED");
    }
}
