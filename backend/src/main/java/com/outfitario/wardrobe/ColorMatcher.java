package com.outfitario.wardrobe;

import com.outfitario.catalog.ColorRepository;
import com.outfitario.integration.imaging.ColorExtractor.ColorShare;
import com.outfitario.recommendation.ColorMath;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Traduce los colores medidos en la foto a colores con nombre del catálogo (el más parecido según CIEDE2000),
 * une los que caen en el mismo color y se queda con los 3 principales, con porcentajes que suman 100.
 */
@Component
@RequiredArgsConstructor
public class ColorMatcher {

    private static final double MIN_SHARE = 0.08;   // por debajo del 8 % se considera ruido (sombras, costuras...)
    private static final int MAX_COLORS = 3;

    private final ColorRepository colorRepository;
    private volatile List<Reference> palette;

    private record Reference(Long colorId, ColorMath.Lab lab) {}

    public List<Garment.ColorPart> match(List<ColorShare> detected) {
        Map<Long, double[]> shareById = new LinkedHashMap<>();
        Map<Long, String> hexById = new LinkedHashMap<>();
        for (ColorShare d : detected) {
            Long colorId = nearest(d.hex());
            shareById.computeIfAbsent(colorId, id -> new double[1])[0] += d.share();
            hexById.putIfAbsent(colorId, d.hex());   // el tono medido del grupo más grande
        }
        List<Long> ids = new ArrayList<>(shareById.keySet());
        ids.sort(Comparator.comparingDouble((Long id) -> shareById.get(id)[0]).reversed());
        List<Long> kept = new ArrayList<>();
        for (Long id : ids) {
            if (kept.isEmpty() || (shareById.get(id)[0] >= MIN_SHARE && kept.size() < MAX_COLORS)) {
                kept.add(id);
            }
        }
        double total = kept.stream().mapToDouble(id -> shareById.get(id)[0]).sum();
        int[] percentages = kept.stream()
                .mapToInt(id -> Math.max(1, (int) Math.round(100 * shareById.get(id)[0] / total)))
                .toArray();
        int diff = 100 - Arrays.stream(percentages).sum();
        percentages[0] += diff;   // el redondeo se ajusta en el color principal para que sumen 100

        List<Garment.ColorPart> parts = new ArrayList<>();
        for (int i = 0; i < kept.size(); i++) {
            Long id = kept.get(i);
            parts.add(new Garment.ColorPart(colorRepository.getReferenceById(id), percentages[i], hexById.get(id)));
        }
        return parts;
    }

    private Long nearest(String hex) {
        ColorMath.Lab lab = ColorMath.lab(hex);
        return palette().stream()
                .min(Comparator.comparingDouble(r -> ColorMath.deltaE2000(lab, r.lab())))
                .orElseThrow(() -> new IllegalStateException("La tabla colors está vacía"))
                .colorId();
    }

    private List<Reference> palette() {
        List<Reference> p = palette;
        if (p == null) {
            // El catálogo de colores casi nunca cambia: se calcula su CIELAB una vez
            p = colorRepository.findAll().stream().map(c -> new Reference(c.getId(), ColorMath.lab(c.getHex()))).toList();
            palette = p;
        }
        return p;
    }
}
