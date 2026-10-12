package com.outfitario.recommendation;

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
        assertThat(r.score()).isCloseTo(0.80, within(1e-9));
    }

    @Test
    void tresColoresSaturadosSinRelacionPuntuanBajo() {
        var r = ColorHarmony.score(List.of(FUCHSIA, ORANGE, GREEN));
        assertThat(r.score()).isLessThan(0.6);
        assertThat(r.score()).isLessThan(ColorHarmony.score(List.of(BLUE, TURQUOISE)).score());
    }
}
