package com.outfitario.insights;

import com.outfitario.catalog.Color;
import com.outfitario.catalog.EssentialItem;
import com.outfitario.catalog.EssentialItemRepository;
import com.outfitario.catalog.Slot;
import com.outfitario.common.NotFoundException;
import com.outfitario.outfit.OutfitSimulator;
import com.outfitario.outfit.OutfitSimulator.Simulation;
import com.outfitario.outfit.OutfitSimulator.Snapshot;
import com.outfitario.recommendation.ColorMath;
import com.outfitario.recommendation.OutfitEngine;
import com.outfitario.recommendation.PreferenceModel;
import com.outfitario.user.FashionPreference;
import com.outfitario.user.User;
import com.outfitario.user.UserRepository;
import com.outfitario.wardrobe.Garment;
import com.outfitario.wardrobe.GarmentColor;
import com.outfitario.wardrobe.GarmentDtos.GarmentResponse;
import com.outfitario.wardrobe.GarmentMapper;
import com.outfitario.wardrobe.Season;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * «Qué me falta» (apartado 7.9): en lugar de decir «te falta una camisa blanca» a secas, simula cada prenda básica
 * en el armario del usuario y cuenta los outfits nuevos que permitiría. También calcula la cobertura de ocasiones
 * y las prendas olvidadas.
 */
@Service
@RequiredArgsConstructor
public class InsightsService {

    private static final int MAX_GAPS = 5;
    /** Por debajo de esta distancia CIEDE2000 dos colores son «el mismo» a efectos de armario. */
    public static final double SAME_COLOR_DELTA_E = 10;
    /** Por debajo de esta distancia entre mezclas de color, dos prendas de la misma categoría son «parecidas». */
    public static final double ALIKE_PALETTE_DELTA_E = 20;
    /** Un color cuenta como «de la prenda» si ocupa al menos este porcentaje (un polo negro y marino es las dos cosas). */
    public static final int SIGNIFICANT_SHARE = 30;
    private static final int FORGOTTEN_DAYS = 90;

    public record GapDto(String code, String categoryCode, Slot slot, String colorCode, String colorHex,
                         String patternCode, String styleCode, int priority, int newOutfits,
                         List<String> coversOccasions, double priorityScore) {}

    /** Un básico, con lo justo para enseñarlo (foto, nombre y color). */
    public record EssentialRefDto(String code, String categoryCode, Slot slot, String colorCode, String colorHex) {}

    /** missingBasic: si no está cubierta, un básico que bastaría para cubrirla (null si haría falta más de uno). */
    public record OccasionCoverageDto(String code, boolean covered, Double bestScore, EssentialRefDto missingBasic) {}

    /** Una prenda de un outfit de ejemplo: o es del armario (garment) o es el básico que falta (essentialCode). */
    public record GapPieceDto(GarmentResponse garment, String essentialCode) {}

    /** Outfit posible si tuviera el básico (no se guarda: es solo para enseñarlo). */
    public record GapOutfitDto(double score, List<String> reasons, List<GapPieceDto> pieces) {}

    private final OutfitSimulator simulator;
    private final EssentialItemRepository essentials;
    private final WardrobeGapRepository gaps;
    private final UserRepository users;
    private final GarmentMapper garmentMapper;
    private final Clock clock;

    /** Los 5 básicos que más outfits nuevos desbloquearían, ordenados por prioridad. */
    @Transactional
    public List<GapDto> gaps(String userPublicId) {
        User user = user(userPublicId);
        Snapshot snapshot = simulator.snapshot(user);
        Map<String, Double> coverage = simulator.coverage(snapshot);
        Set<String> dismissed = new HashSet<>();
        gaps.findByUserIdAndStatus(user.getId(), WardrobeGap.DISMISSED)
                .forEach(g -> dismissed.add(g.getEssentialItem().getCode()));

        record Scored(EssentialItem item, Simulation simulation, List<String> uncovered, double priority) {}
        List<Scored> scored = new ArrayList<>();
        for (EssentialItem b : essentials.findByActiveTrue()) {
            if (dismissed.contains(b.getCode()) || !suits(b, user.getFashionPreference()) || owns(snapshot.garments(), b)) {
                continue;
            }
            OutfitEngine.Item virtual = virtualItem(b);
            Simulation sim = simulator.simulate(snapshot, virtual);
            List<String> uncovered = sim.occasions().stream().filter(o -> coverage.get(o) == null).toList();
            double affinity = 0.5 + PreferenceModel.affinity(PreferenceModel.features(List.of(virtual)), snapshot.preferences());
            // prioridad = desbloquea × (6 − prioridad del básico)/5 × (1 + 0,3·ocasión sin cubrir) × afinidad
            double priority = sim.newOutfits() * (6 - b.getPriority()) / 5.0 * (1 + (uncovered.isEmpty() ? 0 : 0.3)) * affinity;
            if (sim.newOutfits() > 0 || !uncovered.isEmpty()) {
                // + nº de ocasiones nuevas: un básico que permite vestirse para algo nuevo nunca queda con prioridad 0
                scored.add(new Scored(b, sim, uncovered, priority + uncovered.size()));
            }
        }
        List<Scored> top = scored.stream()
                .sorted(Comparator.comparingDouble(Scored::priority).reversed())
                .limit(MAX_GAPS)
                .toList();

        // Se guardan (wardrobe_gaps) para poder descartarlos y para estadísticas
        Instant now = Instant.now(clock);
        gaps.deleteByUserIdAndStatus(user.getId(), WardrobeGap.OPEN);
        for (Scored s : top) {
            WardrobeGap gap = new WardrobeGap();
            gap.setUserId(user.getId());
            gap.setEssentialItem(s.item());
            gap.setUnlockCount(s.simulation().newOutfits());
            gap.setPriorityScore(BigDecimal.valueOf(Math.min(9999, s.priority())).setScale(2, RoundingMode.HALF_UP));
            gap.setComputedAt(now);
            gaps.save(gap);
        }
        return top.stream().map(s -> {
            EssentialItem b = s.item();
            return new GapDto(b.getCode(), b.getCategory().getCode(), b.getCategory().getSlot(),
                    b.getColor() == null ? null : b.getColor().getCode(),
                    b.getColor() == null ? null : b.getColor().getHex(),
                    b.getPattern() == null ? null : b.getPattern().getCode(),
                    b.getStyle() == null ? null : b.getStyle().getCode(),
                    b.getPriority(), s.simulation().newOutfits(), s.uncovered(),
                    Math.round(s.priority() * 100) / 100.0);
        }).toList();
    }

    /** Los mejores outfits (hasta 5) que podría ponerse si tuviera el básico, combinándolo con su armario. */
    @Transactional(readOnly = true)
    public List<GapOutfitDto> gapOutfits(String userPublicId, String essentialCode) {
        User user = user(userPublicId);
        EssentialItem b = essentials.findByCode(essentialCode).orElseThrow(() -> new NotFoundException("gap.notFound"));
        Snapshot snapshot = simulator.snapshot(user);
        Map<Long, Garment> byId = new HashMap<>();
        snapshot.garments().forEach(g -> byId.put(g.getId(), g));
        OutfitEngine.Item virtual = virtualItem(b);
        return simulator.simulate(snapshot, virtual).best().stream()
                .map(c -> new GapOutfitDto(Math.round(c.score() * 10) / 10.0, c.reasons(), c.items().stream()
                        .map(i -> i.id() == virtual.id()
                                ? new GapPieceDto(null, b.getCode())
                                : new GapPieceDto(garmentMapper.toResponse(byId.get(i.id())), null))
                        .toList()))
                .toList();
    }

    /** «No me interesa»: ese básico deja de proponerse. */
    @Transactional
    public void dismiss(String userPublicId, String essentialCode) {
        User user = user(userPublicId);
        EssentialItem b = essentials.findByCode(essentialCode).orElseThrow(() -> new NotFoundException("gap.notFound"));
        WardrobeGap gap = gaps.findByUserIdAndStatus(user.getId(), WardrobeGap.OPEN).stream()
                .filter(g -> g.getEssentialItem().getId().equals(b.getId()))
                .findFirst()
                .orElseGet(() -> {
                    WardrobeGap g = new WardrobeGap();
                    g.setUserId(user.getId());
                    g.setEssentialItem(b);
                    return g;
                });
        gap.setStatus(WardrobeGap.DISMISSED);
        gap.setComputedAt(Instant.now(clock));
        gaps.save(gap);
    }

    /** Para qué ocasiones puede vestirse hoy el usuario y con qué nota. */
    @Transactional(readOnly = true)
    public List<OccasionCoverageDto> occasions(String userPublicId) {
        User user = user(userPublicId);
        Snapshot snapshot = simulator.snapshot(user);
        Map<String, Double> coverage = simulator.coverage(snapshot);
        Map<String, EssentialItem> unlockedBy = coverage.containsValue(null) ? unlockers(user, snapshot, coverage) : Map.of();
        return coverage.entrySet().stream()
                .map(e -> new OccasionCoverageDto(e.getKey(), e.getValue() != null, e.getValue(),
                        Optional.ofNullable(unlockedBy.get(e.getKey())).map(InsightsService::ref).orElse(null)))
                .toList();
    }

    /**
     * Para cada ocasión sin cubrir, el básico que por sí solo permitiría vestirse para ella: el más imprescindible
     * (prioridad 1) y, a igualdad, el que más outfits nuevos da. Solo básicos que encajan con su moda y que no tiene.
     */
    private Map<String, EssentialItem> unlockers(User user, Snapshot snapshot, Map<String, Double> coverage) {
        record Option(EssentialItem item, int newOutfits) {}
        Map<String, Option> best = new HashMap<>();
        for (EssentialItem b : essentials.findByActiveTrue()) {
            if (!suits(b, user.getFashionPreference()) || owns(snapshot.garments(), b)) continue;
            Simulation sim = simulator.simulate(snapshot, virtualItem(b));
            for (String occasion : sim.occasions()) {
                if (coverage.get(occasion) != null) continue;
                Option current = best.get(occasion);
                boolean better = current == null || b.getPriority() < current.item().getPriority()
                        || (b.getPriority() == current.item().getPriority() && sim.newOutfits() > current.newOutfits());
                if (better) best.put(occasion, new Option(b, sim.newOutfits()));
            }
        }
        Map<String, EssentialItem> result = new HashMap<>();
        best.forEach((occasion, option) -> result.put(occasion, option.item()));
        return result;
    }

    private static EssentialRefDto ref(EssentialItem b) {
        return new EssentialRefDto(b.getCode(), b.getCategory().getCode(), b.getCategory().getSlot(),
                b.getColor() == null ? null : b.getColor().getCode(),
                b.getColor() == null ? null : b.getColor().getHex());
    }

    /** Prendas olvidadas: sin usar desde hace 90 días (o nunca, si llevan más de 90 días en el armario). */
    @Transactional(readOnly = true)
    public List<GarmentResponse> underused(String userPublicId) {
        Snapshot snapshot = simulator.snapshot(user(userPublicId));
        LocalDate limit = snapshot.today().minusDays(FORGOTTEN_DAYS);
        Instant createdLimit = Instant.now(clock).minus(FORGOTTEN_DAYS, ChronoUnit.DAYS);
        return snapshot.garments().stream()
                .filter(g -> g.getLastWornOn() == null
                        ? g.getCreatedAt() != null && g.getCreatedAt().isBefore(createdLimit)
                        : g.getLastWornOn().isBefore(limit))
                .map(garmentMapper::toResponse)
                .toList();
    }

    /** ¿Ya tiene una prenda ACTIVE de la misma categoría y del mismo color (ΔE2000 < 10)? */
    public static boolean owns(List<Garment> wardrobe, EssentialItem b) {
        return wardrobe.stream()
                .filter(g -> g.getCategory().getId().equals(b.getCategory().getId()))
                .anyMatch(g -> b.getColor() == null || hasColor(g, b.getColor()));
    }

    /**
     * ¿Tiene la prenda este color como uno de sus colores importantes? No basta con mirar el principal: el análisis
     * de dos fotos de la misma prenda puede dar «negro 53 % + marino 47 %» en una y «marino 54 % + negro 46 %» en otra.
     */
    public static boolean hasColor(Garment g, Color c) {
        return g.getColors().stream()
                .filter(gc -> gc.isPrimary() || gc.getPercentage() >= SIGNIFICANT_SHARE)
                .anyMatch(gc -> sameColor(gc.getColor(), c));
    }

    /**
     * Distancia entre las mezclas de color de dos prendas (CIEDE2000, 0 = misma mezcla). Para cada color de una se
     * busca el más cercano de la otra y se pondera por su porcentaje; se toma el peor de los dos sentidos.
     * Así «negro 53 % + marino 47 %» y «marino 54 % + negro 46 %» dan 0, aunque el color principal sea distinto.
     */
    public static double paletteDistance(Garment a, Garment b) {
        if (a.getColors().isEmpty() || b.getColors().isEmpty()) return Double.MAX_VALUE;
        return Math.max(directedDistance(a, b), directedDistance(b, a));
    }

    private static double directedDistance(Garment from, Garment to) {
        double sum = 0, weight = 0;
        for (GarmentColor x : from.getColors()) {
            double nearest = to.getColors().stream()
                    .mapToDouble(y -> ColorMath.deltaE2000(ColorMath.lab(x.getColor().getHex()), ColorMath.lab(y.getColor().getHex())))
                    .min().orElse(Double.MAX_VALUE);
            sum += x.getPercentage() * nearest;
            weight += x.getPercentage();
        }
        return weight == 0 ? Double.MAX_VALUE : sum / weight;
    }

    public static boolean sameColor(Color a, Color b) {
        return a != null && b != null
                && ColorMath.deltaE2000(ColorMath.lab(a.getHex()), ColorMath.lab(b.getHex())) < SAME_COLOR_DELTA_E;
    }

    public static Color primaryColor(Garment g) {
        return g.getColors().stream()
                .max(Comparator.comparing(GarmentColor::isPrimary).thenComparingInt(GarmentColor::getPercentage))
                .map(GarmentColor::getColor)
                .orElse(null);
    }

    /** ¿Encaja el básico con el tipo de moda que quiere ver el usuario? */
    public static boolean suits(EssentialItem b, FashionPreference preference) {
        return switch (b.getTarget()) {
            case "MENSWEAR" -> preference != FashionPreference.WOMENSWEAR;
            case "WOMENSWEAR" -> preference != FashionPreference.MENSWEAR;
            default -> true;
        };
    }

    /** Prenda «virtual» con los atributos del básico (id negativo para no chocar con prendas reales). */
    private static OutfitEngine.Item virtualItem(EssentialItem b) {
        Color c = b.getColor();
        return new OutfitEngine.Item(-b.getId(), b.getCategory().getSlot(), b.getCategory().getCode(),
                b.getFormality(), b.getWarmth(),
                c == null ? null : c.getCode(), c == null ? null : c.getHex(), c != null && c.isNeutral(),
                b.getPattern() == null ? 0 : b.getPattern().getBoldness(),
                b.getPattern() == null ? null : b.getPattern().getCode(),
                b.getStyle() == null ? Set.of() : Set.of(b.getStyle().getCode()),
                EnumSet.allOf(Season.class), null);
    }

    private User user(String userPublicId) {
        return users.findByPublicId(userPublicId).orElseThrow(() -> new NotFoundException("user.notFound"));
    }
}
