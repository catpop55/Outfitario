package com.outfitario.wardrobe;

import com.outfitario.catalog.Style;
import com.outfitario.integration.storage.SignedUrlService;
import com.outfitario.wardrobe.GarmentDtos.ColorDto;
import com.outfitario.wardrobe.GarmentDtos.GarmentResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Comparator;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** Entidad → DTO. Las imágenes se devuelven como URL firmada de corta duración, nunca como ruta del disco. */
@Component
@RequiredArgsConstructor
public class GarmentMapper {

    static final Duration IMAGE_URL_TTL = Duration.ofHours(1);

    private final SignedUrlService signedUrls;

    public GarmentResponse toResponse(Garment g) {
        return new GarmentResponse(
                g.getPublicId(),
                g.getName(),
                g.getNotes(),
                g.getCategory().getCode(),
                g.isCategoryConfirmed(),
                g.getCategory().getSlot(),
                g.getStatus(),
                g.getSource(),
                g.getFormality(),
                g.getWarmth(),
                g.isFavorite(),
                g.getTimesWorn(),
                g.getLastWornOn(),
                g.getPattern() == null ? null : g.getPattern().getCode(),
                g.getMaterial() == null ? null : g.getMaterial().getCode(),
                g.getColors().stream()
                        .sorted(Comparator.comparing(GarmentColor::isPrimary).reversed()
                                .thenComparing(Comparator.comparingInt(GarmentColor::getPercentage).reversed()))
                        .map(c -> new ColorDto(c.getColor().getCode(), c.getColor().getHex(), c.getDetectedHex(),
                                c.getPercentage(), c.isPrimary()))
                        .toList(),
                g.getStyles().stream().map(Style::getCode).collect(Collectors.toCollection(TreeSet::new)),
                Set.copyOf(g.getSeasons()),
                imageUrl(g, GarmentImage.ImageType.ORIGINAL),
                imageUrl(g, GarmentImage.ImageType.CUTOUT),
                imageUrl(g, GarmentImage.ImageType.THUMBNAIL),
                g.getAiAnalyzedAt() != null,
                g.getCreatedAt());
    }

    private String imageUrl(Garment g, GarmentImage.ImageType type) {
        return g.image(type).map(i -> signedUrls.sign(i.getStorageKey(), IMAGE_URL_TTL)).orElse(null);
    }
}
