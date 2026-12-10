package babyshop.controller;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.common.PageResponse;

import babyshop.dto.review.CreateReviewRequest;
import babyshop.dto.review.UpdateReviewRequest;
import babyshop.dto.review.CustomerReviewResponse;

import babyshop.enums.ReviewStatus;

import babyshop.service.CustomerReviewService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/reviews")
@RequiredArgsConstructor
public class CustomerReviewController {

    private final CustomerReviewService reviewService;

    // ==========================================
    // CREATE REVIEW
    // ==========================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerReviewResponse createReview(

        @AuthenticationPrincipal Jwt jwt,

        @Valid @RequestBody
        CreateReviewRequest request

    ) {

        return reviewService.createReview(
            getUserId(jwt),
            request
        );
    }

    // ==========================================
    // UPDATE REVIEW
    // ==========================================

    @PutMapping("/{reviewId}")
    public CustomerReviewResponse updateReview(

        @AuthenticationPrincipal Jwt jwt,

        @PathVariable Long reviewId,

        @Valid @RequestBody
        UpdateReviewRequest request

    ) {

        return reviewService.updateReview(
            getUserId(jwt),
            reviewId,
            request
        );
    }

    // ==========================================
    // DELETE REVIEW
    // ==========================================

    @DeleteMapping("/{reviewId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteReview(

        @AuthenticationPrincipal Jwt jwt,

        @PathVariable Long reviewId

    ) {

        reviewService.deleteReview(
            getUserId(jwt),
            reviewId
        );
    }

    // ==========================================
    // GET MY REVIEWS
    // ==========================================

    @GetMapping
    public PageResponse<CustomerReviewResponse> getMyReviews(

        @AuthenticationPrincipal Jwt jwt,

        @RequestParam(required = false)
        ReviewStatus status,

        @RequestParam(defaultValue = "0")
        int page,

        @RequestParam(defaultValue = "20")
        int size

    ) {

        return reviewService.getMyReviews(
            getUserId(jwt),
            status,
            page,
            size
        );
    }

    // ==========================================
    // GET MY REVIEW DETAIL
    // ==========================================

    @GetMapping("/{reviewId}")
    public CustomerReviewResponse getMyReview(

        @AuthenticationPrincipal Jwt jwt,

        @PathVariable Long reviewId

    ) {

        return reviewService.getMyReview(
            getUserId(jwt),
            reviewId
        );
    }

    // ==========================================
    // GET MY PRODUCT REVIEW
    // ==========================================

    @GetMapping("/product/{productId}")
    public CustomerReviewResponse getMyProductReview(

        @AuthenticationPrincipal Jwt jwt,

        @PathVariable Long productId

    ) {

        return reviewService.getMyProductReview(
            getUserId(jwt),
            productId
        );
    }

    // ==========================================
    // JWT USER ID
    // ==========================================

    private Long getUserId(Jwt jwt) {

        return Long.valueOf(jwt.getSubject());
    }
}