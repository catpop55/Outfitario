package com.outfitario.catalog;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/catalog")
@RequiredArgsConstructor
public class CatalogController {

    private final CategoryRepository categoryRepository;

    public record CategoryDto(String code, String parentCode, Slot slot, int defaultFormality) {}

    /** Público y cacheable: el frontend traduce el código con i18n (catalog.category.CODE). */
    @GetMapping("/categories")
    public List<CategoryDto> categories() {
        return categoryRepository.findByActiveTrueOrderBySortOrder().stream()
                .map(c -> new CategoryDto(c.getCode(),
                        c.getParent() == null ? null : c.getParent().getCode(),
                        c.getSlot(), c.getDefaultFormality()))
                .toList();
    }
}
