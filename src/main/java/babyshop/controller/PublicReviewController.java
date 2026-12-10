package babyshop.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.common.PageResponse;
import babyshop.dto.review.ProductRatingResponse;
import babyshop.dto.review.ReviewResponse;

import babyshop.enums.ReviewSortType;

import babyshop.service.ProductRatingService;
import babyshop.service.PublicReviewService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/products/{productId}")
@RequiredArgsConstructor
public class PublicReviewController {

    private final PublicReviewService reviewService;

    private final ProductRatingService ratingService;

    @GetMapping("/reviews")
    public PageResponse<ReviewResponse> getReviews(

        @PathVariable Long productId,

        @AuthenticationPrincipal Jwt jwt,

        @RequestParam(required = false)
        Integer rating,

        @RequestParam(defaultValue = "NEWEST")
        ReviewSortType sort,

        @RequestParam(defaultValue = "0")
        int page,

        @RequestParam(defaultValue = "20")
        int size

    ) {

        Long currentUserId = jwt == null
            ? null
            : Long.valueOf(jwt.getSubject());

        return reviewService.getProductReviews(
            productId,
            currentUserId,
            rating,
            sort,
            page,
            size
        );
    }

    @GetMapping("/rating")
    public ProductRatingResponse getRating(

        @PathVariable Long productId

    ) {

        return ratingService.getProductRating(
            productId
        );
    }
}