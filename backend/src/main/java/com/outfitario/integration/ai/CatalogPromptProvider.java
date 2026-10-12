package com.outfitario.integration.ai;

import com.outfitario.catalog.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

/** Construye la lista de códigos válidos que se envía a la IA (sale de la BD, no está fija en el código). */
@Component
@RequiredArgsConstructor
public class CatalogPromptProvider {

    private final CategoryRepository categories;

    public String validCodes() {
        return "Categorías: " + categories.findByActiveTrueOrderBySortOrder().stream()
                .filter(c -> c.getParent() != null)
                .map(c -> c.getCode())
                .collect(Collectors.joining(", "));
    }
}
