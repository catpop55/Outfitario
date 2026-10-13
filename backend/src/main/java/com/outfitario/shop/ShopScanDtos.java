package com.outfitario.shop;

import com.outfitario.wardrobe.GarmentDtos.GarmentResponse;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class ShopScanDtos {

    private ShopScanDtos() {}

    /** Un outfit posible con la prenda de la tienda (no se guarda como outfit: es solo para el veredicto). */
    public record ShopOutfit(double score, List<String> reasons, List<GarmentResponse> garments) {}

    /**
     * @param compatibility media de los 5 mejores outfits con la prenda (0-100)
     * @param newOutfits    outfits distintos con nota ≥ 60 que permitiría
     * @param costPerUse    precio ÷ usos estimados al año (null si no se indicó precio)
     * @param pros, cons    motivos a favor y en contra (claves i18n con parámetros)
     */
    public record ShopScanResponse(String id, GarmentResponse candidate, BigDecimal price, String storeName,
                                   ShopScan.Verdict verdict, double compatibility, int newOutfits, Double costPerUse,
                                   List<GarmentResponse> similar, String coversGap, List<String> pros, List<String> cons,
                                   List<ShopOutfit> outfits, ShopScan.Decision decision,
                                   Instant createdAt, Instant expiresAt) {}
}
