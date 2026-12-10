package babyshop.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import babyshop.dto.common.PageResponse;
import babyshop.dto.review.AdminReviewResponse;
import babyshop.dto.review.RejectReviewRequest;

import babyshop.enums.ReviewStatus;

import babyshop.service.AdminReviewService;
import babyshop.service.ReviewModerationService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/reviews")
@RequiredArgsConstructor
public class AdminReviewController {

    private final AdminReviewService reviewService;

    private final ReviewModerationService moderationService;

    @GetMapping
    public PageResponse<AdminReviewResponse> getReviews(

        @AuthenticationPrincipal Jwt jwt,

        @RequestParam(required = false)
        ReviewStatus status,

        @RequestParam(required = false)
        Long productId,

        @RequestParam(required = false)
        Long userId,

        @RequestParam(required = false)
        Integer rating,

        @RequestParam(defaultValue = "0")
        int page,

        @RequestParam(defaultValue = "20")
        int size

    ) {

        return reviewService.getReviews(
            getUserId(jwt),
            status,
            productId,
            userId,
            rating,
            page,
            size
        );
    }

    @GetMapping("/{reviewId}")
    public AdminReviewResponse getReview(

        @AuthenticationPrincipal Jwt jwt,

        @PathVariable Long reviewId

    ) {

        return reviewService.getReview(
            getUserId(jwt),
            reviewId
        );
    }

    @PatchMapping("/{reviewId}/approve")
    public AdminReviewResponse approveReview(

        @AuthenticationPrincipal Jwt jwt,

        @PathVariable Long reviewId

    ) {

        return moderationService.approveReview(
            getUserId(jwt),
            reviewId
        );
    }

    @PatchMapping("/{reviewId}/reject")
    public AdminReviewResponse rejectReview(

        @AuthenticationPrincipal Jwt jwt,

        @PathVariable Long reviewId,

        @Valid @RequestBody RejectReviewRequest request

    ) {

        return moderationService.rejectReview(
            getUserId(jwt),
            reviewId,
            request.reason()
        );
    }

    @PatchMapping("/{reviewId}/hide")
    public AdminReviewResponse hideReview(

        @AuthenticationPrincipal Jwt jwt,

        @PathVariable Long reviewId

    ) {

        return moderationService.hideReview(
            getUserId(jwt),
            reviewId
        );
    }

    @PatchMapping("/{reviewId}/republish")
    public AdminReviewResponse republishReview(

        @AuthenticationPrincipal Jwt jwt,

        @PathVariable Long reviewId

    ) {

        return moderationService.republishReview(
            getUserId(jwt),
            reviewId
        );
    }

    @PatchMapping("/{reviewId}/reopen")
    public AdminReviewResponse reopenReview(

        @AuthenticationPrincipal Jwt jwt,

        @PathVariable Long reviewId

    ) {

        return moderationService.reopenReview(
            getUserId(jwt),
            reviewId
        );
    }

    private Long getUserId(Jwt jwt) {

        return Long.valueOf(jwt.getSubject());
    }
}