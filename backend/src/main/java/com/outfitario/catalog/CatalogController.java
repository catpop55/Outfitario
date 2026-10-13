package com.outfitario.catalog;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Catálogos públicos y cacheables: el frontend traduce cada código con i18n (catalog.<tipo>.CODE). */
@RestController
@RequestMapping("/api/v1/catalog")
@RequiredArgsConstructor
public class CatalogController {

    private final CategoryRepository categoryRepository;
    private final ColorRepository colorRepository;
    private final StyleRepository styleRepository;
    private final PatternRepository patternRepository;
    private final MaterialRepository materialRepository;
    private final OccasionRepository occasionRepository;

    public record CategoryDto(String code, String parentCode, Slot slot, int defaultFormality, int defaultWarmth) {}

    public record ColorDto(String code, String hex, String family, boolean neutral) {}

    public record StyleDto(String code) {}

    public record PatternDto(String code, int boldness) {}

    public record MaterialDto(String code, int warmth) {}

    public record OccasionDto(String code, int minFormality, int maxFormality, String icon) {}

    @GetMapping("/categories")
    public List<CategoryDto> categories() {
        return categoryRepository.findByActiveTrueOrderBySortOrder().stream()
                .map(c -> new CategoryDto(c.getCode(),
                        c.getParent() == null ? null : c.getParent().getCode(),
                        c.getSlot(), c.getDefaultFormality(), c.getDefaultWarmth()))
                .toList();
    }

    @GetMapping("/colors")
    public List<ColorDto> colors() {
        return colorRepository.findAllByOrderBySortOrder().stream()
                .map(c -> new ColorDto(c.getCode(), c.getHex(), c.getFamily(), c.isNeutral()))
                .toList();
    }

    @GetMapping("/styles")
    public List<StyleDto> styles() {
        return styleRepository.findAllByOrderBySortOrder().stream().map(s -> new StyleDto(s.getCode())).toList();
    }

    @GetMapping("/patterns")
    public List<PatternDto> patterns() {
        return patternRepository.findAllByOrderByBoldnessAscCodeAsc().stream()
                .map(p -> new PatternDto(p.getCode(), p.getBoldness()))
                .toList();
    }

    @GetMapping("/materials")
    public List<MaterialDto> materials() {
        return materialRepository.findAllByOrderByCode().stream()
                .map(m -> new MaterialDto(m.getCode(), m.getWarmth()))
                .toList();
    }

    @GetMapping("/occasions")
    public List<OccasionDto> occasions() {
        return occasionRepository.findAllByOrderBySortOrder().stream()
                .map(o -> new OccasionDto(o.getCode(), o.getMinFormality(), o.getMaxFormality(), o.getIcon()))
                .toList();
    }
}
