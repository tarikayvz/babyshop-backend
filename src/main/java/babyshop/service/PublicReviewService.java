package babyshop.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.common.PageResponse;
import babyshop.dto.review.ReviewResponse;

import babyshop.entity.Product;
import babyshop.entity.ProductReview;

import babyshop.enums.ProductStatus;
import babyshop.enums.ReviewSortType;
import babyshop.enums.ReviewStatus;

import babyshop.exception.ApiException;

import babyshop.repository.ProductRepository;
import babyshop.repository.ProductReviewRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PublicReviewService {

    private final ProductRepository productRepository;

    private final ProductReviewRepository reviewRepository;

    private final ReviewQueryService reviewQueryService;

    // ==========================================
    // PUBLIC PRODUCT REVIEWS
    // ==========================================

    public PageResponse<ReviewResponse> getProductReviews(

        Long productId,

        Long currentUserId,

        Integer rating,

        ReviewSortType sort,

        int page,

        int size

    ) {

        requireActiveProduct(productId);

        validateFilters(rating, page, size);

        ReviewSortType sortType =
            sort == null
                ? ReviewSortType.NEWEST
                : sort;

        Page<ProductReview> reviews;

        if (sortType == ReviewSortType.MOST_HELPFUL) {

            reviews = reviewRepository
                .findMostHelpfulReviews(
                    productId,
                    ReviewStatus.APPROVED,
                    rating,
                    PageRequest.of(page, size)
                );

        } else {

            Pageable pageable = PageRequest.of(
                page,
                size,
                createSort(sortType)
            );

            if (rating == null) {

                reviews = reviewRepository
                    .findByProductIdAndStatus(
                        productId,
                        ReviewStatus.APPROVED,
                        pageable
                    );

            } else {

                reviews = reviewRepository
                    .findByProductIdAndStatusAndRating(
                        productId,
                        ReviewStatus.APPROVED,
                        rating,
                        pageable
                    );
            }
        }

        return PageResponse.from(
            reviewQueryService.toPublicPage(
                reviews,
                currentUserId
            )
        );
    }

    // ==========================================
    // SORTING
    // ==========================================

    private Sort createSort(ReviewSortType sortType) {

        Sort newest = Sort.by(
            Sort.Direction.DESC,
            "publishedAt",
            "id"
        );

        return switch (sortType) {

            case NEWEST -> newest;

            case OLDEST -> Sort.by(
                Sort.Direction.ASC,
                "publishedAt",
                "id"
            );

            case HIGHEST_RATING -> Sort.by(
                Sort.Direction.DESC,
                "rating"
            ).and(newest);

            case LOWEST_RATING -> Sort.by(
                Sort.Direction.ASC,
                "rating"
            ).and(newest);

            case MOST_HELPFUL -> Sort.unsorted();
        };
    }

    // ==========================================
    // VALIDATION
    // ==========================================

    private void validateFilters(
        Integer rating,
        int page,
        int size
    ) {

        if (
            rating != null
            && (rating < 1 || rating > 5)
        ) {

            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_RATING",
                "Puan 1 ile 5 arasinda olmalidir."
            );
        }

        if (page < 0 || size < 1 || size > 100) {

            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_PAGINATION",
                "Gecersiz sayfalama parametreleri."
            );
        }
    }

    private void requireActiveProduct(Long productId) {

        Product product = productRepository
            .findById(productId)
            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "PRODUCT_NOT_FOUND",
                "Urun bulunamadi."
            ));

        if (product.getStatus() != ProductStatus.ACTIVE) {

            throw new ApiException(
                HttpStatus.NOT_FOUND,
                "PRODUCT_NOT_FOUND",
                "Urun bulunamadi."
            );
        }
    }
}