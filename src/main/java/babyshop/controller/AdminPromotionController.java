package babyshop.controller;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import babyshop.dto.common.PageResponse;
import babyshop.dto.promotion.PromotionRequest;
import babyshop.dto.promotion.PromotionResponse;

import babyshop.enums.PromotionStatus;
import babyshop.enums.PromotionType;

import babyshop.service.AdminPromotionService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/promotions")
@RequiredArgsConstructor
public class AdminPromotionController {

    private final AdminPromotionService promotionService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PromotionResponse create(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody PromotionRequest request
    ) {

        return promotionService.createPromotion(
            getUserId(jwt), request
        );
    }

    @GetMapping
    public PageResponse<PromotionResponse> getAll(
        @AuthenticationPrincipal Jwt jwt,
        @RequestParam(required = false) PromotionStatus status,
        @RequestParam(required = false) PromotionType type,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {

        return promotionService.getPromotions(
            getUserId(jwt), status, type, page, size
        );
    }

    @GetMapping("/{promotionId}")
    public PromotionResponse get(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable Long promotionId
    ) {

        return promotionService.getPromotion(
            getUserId(jwt), promotionId
        );
    }

    @PutMapping("/{promotionId}")
    public PromotionResponse update(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable Long promotionId,
        @Valid @RequestBody PromotionRequest request
    ) {

        return promotionService.updatePromotion(
            getUserId(jwt), promotionId, request
        );
    }

    @PatchMapping("/{promotionId}/activate")
    public PromotionResponse activate(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable Long promotionId
    ) {

        return promotionService.activatePromotion(
            getUserId(jwt), promotionId
        );
    }

    @PatchMapping("/{promotionId}/deactivate")
    public PromotionResponse deactivate(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable Long promotionId
    ) {

        return promotionService.deactivatePromotion(
            getUserId(jwt), promotionId
        );
    }

    @PatchMapping("/{promotionId}/archive")
    public PromotionResponse archive(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable Long promotionId
    ) {

        return promotionService.archivePromotion(
            getUserId(jwt), promotionId
        );
    }

    private Long getUserId(Jwt jwt) {

        return Long.valueOf(jwt.getSubject());
    }
}