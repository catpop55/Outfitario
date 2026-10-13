package com.outfitario.wardrobe;

import com.outfitario.catalog.Category;
import com.outfitario.common.DomainException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Test unitario puro: no arranca Spring ni necesita base de datos. */
class GarmentTest {

    @Test
    void confirmarUnBorradorLaActiva() {
        Garment g = draftWith(concreteCategory());
        Instant now = Instant.parse("2026-11-10T10:00:00Z");

        g.confirm(now);

        assertThat(g.getStatus()).isEqualTo(GarmentStatus.ACTIVE);
        assertThat(g.getUserConfirmedAt()).isEqualTo(now);
    }

    @Test
    void noSePuedeConfirmarDosVeces() {
        Garment g = draftWith(concreteCategory());
        g.confirm(Instant.now());

        assertThatThrownBy(() -> g.confirm(Instant.now())).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void noSePuedeConfirmarSinElegirUnTipoConcreto() {
        Garment g = draftWith(groupCategory());   // p. ej. «Partes de arriba» en vez de «Camisa»

        assertThatThrownBy(() -> g.confirm(Instant.now()))
                .isInstanceOf(DomainException.class)
                .hasMessage("garment.categoryRequired");
        assertThat(g.getStatus()).isEqualTo(GarmentStatus.DRAFT);
    }

    @Test
    void unaPrendaDelArmarioPuedeIrALaLavadoraYVolver() {
        Garment g = draftWith(concreteCategory());
        g.confirm(Instant.now());

        g.changeStatus(GarmentStatus.IN_LAUNDRY);
        assertThat(g.getStatus()).isEqualTo(GarmentStatus.IN_LAUNDRY);
        g.changeStatus(GarmentStatus.ACTIVE);
        assertThat(g.getStatus()).isEqualTo(GarmentStatus.ACTIVE);
    }

    @Test
    void unBorradorNoCambiaDeEstadoSinConfirmar() {
        Garment g = draftWith(concreteCategory());

        assertThatThrownBy(() -> g.changeStatus(GarmentStatus.ACTIVE)).isInstanceOf(DomainException.class);
    }

    @Test
    void marcarComoPuestaSumaUsosYGuardaLaFechaMasReciente() {
        Garment g = new Garment();

        g.markWorn(LocalDate.of(2026, 11, 20));
        g.markWorn(LocalDate.of(2026, 11, 5));   // registro atrasado: no debe pisar la fecha más reciente

        assertThat(g.getTimesWorn()).isEqualTo(2);
        assertThat(g.getLastWornOn()).isEqualTo(LocalDate.of(2026, 11, 20));
    }

    private static Garment draftWith(Category category) {
        Garment g = new Garment();
        g.setCategory(category);
        return g;
    }

    /** Las categorías del catálogo no tienen setters (son de solo lectura): se rellenan por reflexión. */
    private static Category groupCategory() {
        Category c = new Category();
        ReflectionTestUtils.setField(c, "code", "TOPS");
        return c;
    }

    private static Category concreteCategory() {
        Category c = new Category();
        ReflectionTestUtils.setField(c, "code", "SHIRT");
        ReflectionTestUtils.setField(c, "parent", groupCategory());
        return c;
    }
}
