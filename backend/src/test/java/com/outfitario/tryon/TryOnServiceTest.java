package com.outfitario.tryon;

import com.outfitario.catalog.Category;
import com.outfitario.catalog.Slot;
import com.outfitario.common.DomainException;
import com.outfitario.integration.storage.StorageService;
import com.outfitario.wardrobe.Garment;
import com.outfitario.wardrobe.GarmentImage;
import com.outfitario.wardrobe.GarmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;

import java.io.UncheckedIOException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Test unitario del probador: sin Spring, sin BD y sin el servicio de Python (todo simulado). */
class TryOnServiceTest {

    private static final String USER = "u1";

    private final TryOnClient client = mock(TryOnClient.class);
    private final GarmentRepository garments = mock(GarmentRepository.class);
    private final StorageService storage = mock(StorageService.class);
    private TryOnService service;

    @BeforeEach
    void setUp() {
        service = new TryOnService(client, garments, storage, mock(PlatformTransactionManager.class));
        when(storage.get(anyString())).thenAnswer(inv -> {
            String key = inv.getArgument(0);
            if (key.contains("/tryon/")) throw new UncheckedIOException(new IOException("no está en caché"));
            return key.getBytes();
        });
        when(client.tryOn(any(), any(), any(), anyString(), anyString(), anyInt())).thenReturn(new byte[]{1});
    }

    @Test
    void vistePrimeroLoDeAbajoYLuegoDeDentroAfuera() {
        garment("coat", Slot.OUTERWEAR);
        garment("jeans", Slot.BOTTOM);
        garment("shirt", Slot.TOP);

        List<Integer> progress = new ArrayList<>();
        boolean finished = service.generate(service.prepare(USER, new TryOnRequest("lucia", List.of("coat", "jeans", "shirt"), 42)),
                progress::add, () -> false);

        assertThat(finished).isTrue();
        assertThat(progress).containsExactly(1, 2, 3);   // avisa antes de cada prenda
        InOrder order = inOrder(client);
        // primera pasada sobre el modelo; las siguientes, sobre la imagen anterior
        order.verify(client).tryOn(eq("lucia"), isNull(), eq(photo("jeans")), eq("bottoms"), eq("auto"), eq(42));
        order.verify(client).tryOn(eq("lucia"), any(byte[].class), eq(photo("shirt")), eq("tops"), eq("auto"), eq(42));
        order.verify(client).tryOn(eq("lucia"), any(byte[].class), eq(photo("coat")), eq("tops"), eq("auto"), eq(42));
        verify(storage).put(anyString(), any(), eq("image/png"));
    }

    @Test
    void ignoraZapatosYComplementos() {
        garment("shoes", Slot.FOOTWEAR);
        garment("tee", Slot.TOP);

        TryOnService.Plan plan = service.prepare(USER, new TryOnRequest("lucia", List.of("shoes", "tee"), 1));
        assertThat(plan.garments()).isEqualTo(1);
        service.generate(plan, n -> {}, () -> false);

        verify(client).tryOn(eq("lucia"), isNull(), eq(photo("tee")), eq("tops"), eq("auto"), eq(1));
        verify(client, never()).tryOn(any(), any(), eq(photo("shoes")), anyString(), anyString(), anyInt());
    }

    @Test
    void sinNadaQueVestirDaError() {
        garment("bag", Slot.BAG);

        assertThatThrownBy(() -> service.prepare(USER, new TryOnRequest("lucia", List.of("bag"), 42)))
                .isInstanceOf(DomainException.class)
                .hasMessage("tryon.nothingToWear");
    }

    @Test
    void sabeSiYaSeHabiaGeneradoLoMismo() {
        garment("tee", Slot.TOP);
        TryOnService.Plan plan = service.prepare(USER, new TryOnRequest("lucia", List.of("tee"), 42));
        assertThat(service.isCached(plan)).isFalse();

        when(storage.get(anyString())).thenAnswer(inv -> inv.getArgument(0, String.class).getBytes());
        assertThat(service.isCached(plan)).isTrue();
        assertThat(plan.resultKey()).startsWith("users/" + USER + "/tryon/").endsWith(".png");
        // otra variante (otra semilla) es otro resultado
        assertThat(service.prepare(USER, new TryOnRequest("lucia", List.of("tee"), 43)).resultKey())
                .isNotEqualTo(plan.resultKey());
    }

    @Test
    void siSeCancelaAMediasNoSigueNiGuardaNada() {
        garment("jeans", Slot.BOTTOM);
        garment("shirt", Slot.TOP);
        TryOnService.Plan plan = service.prepare(USER, new TryOnRequest("lucia", List.of("jeans", "shirt"), 42));
        List<Integer> progress = new ArrayList<>();

        boolean finished = service.generate(plan, progress::add, () -> !progress.isEmpty());   // se cancela tras empezar

        assertThat(finished).isFalse();
        assertThat(progress).containsExactly(1);
        verify(client, never()).tryOn(any(), any(), eq(photo("shirt")), anyString(), anyString(), anyInt());
        verify(storage, never()).put(anyString(), any(), anyString());
    }

    // -----------------------------------------------------------------------------------------------------------

    private static byte[] photo(String id) {
        return ("key-" + id).getBytes();
    }

    private void garment(String id, Slot slot) {
        Category c = new Category();
        ReflectionTestUtils.setField(c, "code", id.toUpperCase());
        ReflectionTestUtils.setField(c, "slot", slot);
        Garment g = new Garment();
        g.setCategory(c);
        g.addImage(new GarmentImage(GarmentImage.ImageType.ORIGINAL, "key-" + id, 100, 100, 10));
        when(garments.findByPublicIdAndUser_PublicId(id, USER)).thenReturn(Optional.of(g));
    }
}
