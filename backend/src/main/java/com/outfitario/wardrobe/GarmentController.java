package com.outfitario.wardrobe;

import com.outfitario.common.PageResponse;
import com.outfitario.wardrobe.GarmentDtos.GarmentResponse;
import com.outfitario.wardrobe.GarmentDtos.GarmentUpdateRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/garments")
@RequiredArgsConstructor
public class GarmentController {

    private final GarmentService garmentService;

    @GetMapping
    public PageResponse<GarmentResponse> list(@AuthenticationPrincipal Jwt jwt,
                                              @RequestParam(required = false) GarmentStatus status,
                                              @RequestParam(required = false) String category,
                                              @PageableDefault(size = 30, sort = "createdAt", direction = Sort.Direction.DESC)
                                              Pageable pageable) {
        return garmentService.list(jwt.getSubject(), status, category, pageable);
    }

    @GetMapping("/{id}")
    public GarmentResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return garmentService.get(jwt.getSubject(), id);
    }

    @PatchMapping("/{id}")
    public GarmentResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                                  @Valid @RequestBody GarmentUpdateRequest request) {
        return garmentService.update(jwt.getSubject(), id, request);
    }
}
