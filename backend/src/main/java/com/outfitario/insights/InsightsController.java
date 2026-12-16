package com.outfitario.insights;

import com.outfitario.insights.InsightsService.GapDto;
import com.outfitario.insights.InsightsService.GapOutfitDto;
import com.outfitario.insights.InsightsService.OccasionCoverageDto;
import com.outfitario.wardrobe.GarmentDtos.GarmentResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/insights")
@RequiredArgsConstructor
public class InsightsController {

    private final InsightsService insights;

    @GetMapping("/gaps")
    public List<GapDto> gaps(@AuthenticationPrincipal Jwt jwt) {
        return insights.gaps(jwt.getSubject());
    }

    /** Outfits de ejemplo con un básico que no tiene (la pieza que falta va marcada con essentialCode). */
    @GetMapping("/gaps/{code}/outfits")
    public List<GapOutfitDto> gapOutfits(@AuthenticationPrincipal Jwt jwt, @PathVariable String code) {
        return insights.gapOutfits(jwt.getSubject(), code);
    }

    @PostMapping("/gaps/{code}/dismiss")
    public ResponseEntity<Void> dismiss(@AuthenticationPrincipal Jwt jwt, @PathVariable String code) {
        insights.dismiss(jwt.getSubject(), code);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/occasions")
    public List<OccasionCoverageDto> occasions(@AuthenticationPrincipal Jwt jwt) {
        return insights.occasions(jwt.getSubject());
    }

    @GetMapping("/underused")
    public List<GarmentResponse> underused(@AuthenticationPrincipal Jwt jwt) {
        return insights.underused(jwt.getSubject());
    }
}
