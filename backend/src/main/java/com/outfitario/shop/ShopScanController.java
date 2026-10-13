package com.outfitario.shop;

import com.outfitario.shop.ShopScanDtos.ShopScanResponse;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/shop-scans")
@RequiredArgsConstructor
public class ShopScanController {

    private final ShopScanService shopScans;

    /** Multipart: photo (obligatoria), categoryCode (qué es), price, storeName y patternCode (opcionales). */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ShopScanResponse> analyze(
            @AuthenticationPrincipal Jwt jwt,
            @RequestPart("photo") MultipartFile photo,
            @RequestParam @Size(max = 40) String categoryCode,
            @RequestParam(required = false) @DecimalMin("0") @DecimalMax("99999") BigDecimal price,
            @RequestParam(required = false) @Size(max = 100) String storeName,
            @RequestParam(required = false) @Size(max = 30) String patternCode) throws IOException {
        ShopScanResponse scan = shopScans.analyze(jwt.getSubject(), photo.getBytes(), categoryCode, price, storeName, patternCode);
        return ResponseEntity.created(URI.create("/api/v1/shop-scans/" + scan.id())).body(scan);
    }

    @GetMapping
    public List<ShopScanResponse> history(@AuthenticationPrincipal Jwt jwt) {
        return shopScans.history(jwt.getSubject());
    }

    @GetMapping("/{id}")
    public ShopScanResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return shopScans.get(jwt.getSubject(), id);
    }

    @PostMapping("/{id}/purchase")
    public ShopScanResponse purchase(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return shopScans.purchase(jwt.getSubject(), id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> discard(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        shopScans.discard(jwt.getSubject(), id);
        return ResponseEntity.noContent().build();
    }
}
