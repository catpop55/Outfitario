package com.outfitario.wardrobe;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Test unitario puro: no arranca Spring ni necesita base de datos. */
class GarmentTest {

    @Test
    void confirmarUnBorradorLaActiva() {
        Garment g = new Garment();
        Instant now = Instant.parse("2026-11-10T10:00:00Z");

        g.confirm(now);

        assertThat(g.getStatus()).isEqualTo(GarmentStatus.ACTIVE);
        assertThat(g.getUserConfirmedAt()).isEqualTo(now);
    }

    @Test
    void noSePuedeConfirmarDosVeces() {
        Garment g = new Garment();
        g.confirm(Instant.now());

        assertThatThrownBy(() -> g.confirm(Instant.now())).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void marcarComoPuestaSumaUsosYGuardaLaFechaMasReciente() {
        Garment g = new Garment();

        g.markWorn(LocalDate.of(2026, 11, 20));
        g.markWorn(LocalDate.of(2026, 11, 5));   // registro atrasado: no debe pisar la fecha más reciente

        assertThat(g.getTimesWorn()).isEqualTo(2);
        assertThat(g.getLastWornOn()).isEqualTo(LocalDate.of(2026, 11, 20));
    }
}
