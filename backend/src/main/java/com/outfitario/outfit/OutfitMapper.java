package com.outfitario.outfit;

import com.outfitario.catalog.Color;
import com.outfitario.catalog.Slot;
import com.outfitario.catalog.Style;
import com.outfitario.outfit.OutfitDtos.OutfitResponse;
import com.outfitario.recommendation.OutfitEngine;
import com.outfitario.wardrobe.Garment;
import com.outfitario.wardrobe.GarmentColor;
import com.outfitario.wardrobe.GarmentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class OutfitMapper {

    /** Orden de lectura de un outfit: de la cabeza a los pies y, al final, bolso y complementos. */
    private static final List<Slot> DISPLAY_ORDER = List.of(Slot.HEADWEAR, Slot.OUTERWEAR, Slot.MIDLAYER, Slot.TOP,
            Slot.ONE_PIECE, Slot.BOTTOM, Slot.FOOTWEAR, Slot.BAG, Slot.ACCESSORY);

    private final GarmentMapper garmentMapper;

    public OutfitResponse toResponse(Outfit o) {
        return new OutfitResponse(
                o.getPublicId(),
                o.getName(),
                o.getStatus(),
                o.getSource(),
                o.getOccasion() == null ? null : o.getOccasion().getCode(),
                o.getSeason(),
                o.getTargetTempC() == null ? null : o.getTargetTempC().doubleValue(),
                o.getScore() == null ? 0 : o.getScore().doubleValue(),
                o.getScoreBreakdown(),
                o.getExplanation() == null ? List.of() : o.getExplanation(),
                o.isFavorite(),
                o.getCreatedAt(),
                o.getItems().stream()
                        .sorted(Comparator.comparingInt(i -> DISPLAY_ORDER.indexOf(i.getSlot())))
                        .map(i -> garmentMapper.toResponse(i.getGarment()))
                        .toList());
    }

    /** Prenda → vector de atributos que usa el motor (apartado 7.2). */
    public static OutfitEngine.Item toItem(Garment g) {
        Color color = g.getColors().stream()
                .max(Comparator.comparing(GarmentColor::isPrimary).thenComparingInt(GarmentColor::getPercentage))
                .map(GarmentColor::getColor)
                .orElse(null);
        return new OutfitEngine.Item(
                g.getId(),
                g.getCategory().getSlot(),
                g.getCategory().getCode(),
                g.getFormality(),
                g.getWarmth(),
                color == null ? null : color.getCode(),
                color == null ? null : color.getHex(),
                color != null && color.isNeutral(),
                g.getPattern() == null ? 0 : g.getPattern().getBoldness(),
                g.getPattern() == null ? null : g.getPattern().getCode(),
                g.getStyles().stream().map(Style::getCode).collect(Collectors.toSet()),
                g.getSeasons().isEmpty() ? EnumSet.noneOf(com.outfitario.wardrobe.Season.class) : EnumSet.copyOf(g.getSeasons()),
                g.getLastWornOn());
    }
}
