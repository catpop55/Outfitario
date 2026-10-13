package com.outfitario.outfit;

import com.outfitario.outfit.OutfitDtos.FeedbackRequest;
import com.outfitario.outfit.OutfitDtos.GenerateRequest;
import com.outfitario.outfit.OutfitDtos.GenerateResponse;
import com.outfitario.outfit.OutfitDtos.OutfitResponse;
import com.outfitario.outfit.OutfitDtos.OutfitUpdateRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/outfits")
@RequiredArgsConstructor
public class OutfitController {

    private final OutfitService outfitService;

    @PostMapping("/generate")
    public GenerateResponse generate(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody GenerateRequest request) {
        return outfitService.generate(jwt.getSubject(), request);
    }

    /** Por defecto, los guardados. */
    @GetMapping
    public List<OutfitResponse> list(@AuthenticationPrincipal Jwt jwt,
                                     @RequestParam(defaultValue = "SAVED") OutfitStatus status) {
        return outfitService.list(jwt.getSubject(), status);
    }

    @GetMapping("/{id}")
    public OutfitResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return outfitService.get(jwt.getSubject(), id);
    }

    @PatchMapping("/{id}")
    public OutfitResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                                 @Valid @RequestBody OutfitUpdateRequest request) {
        return outfitService.update(jwt.getSubject(), id, request.name(), request.favorite());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        outfitService.delete(jwt.getSubject(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/feedback")
    public OutfitResponse feedback(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                                   @Valid @RequestBody FeedbackRequest request) {
        return outfitService.feedback(jwt.getSubject(), id, request.type(), request.reason());
    }
}
