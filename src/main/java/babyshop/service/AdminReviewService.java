package babyshop.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.data.jpa.domain.Specification;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.common.PageResponse;

import babyshop.dto.review.AdminReviewResponse;

import babyshop.entity.ProductReview;

import babyshop.enums.ReviewStatus;

import babyshop.exception.ApiException;

import babyshop.repository.ProductReviewRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminReviewService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final ProductReviewRepository reviewRepository;

    private final ReviewAccessService reviewAccessService;

    private final ReviewQueryService reviewQueryService;

    // ==========================================
    // GET REVIEWS
    // ==========================================

    public PageResponse<AdminReviewResponse> getReviews(

        Long adminId,

        ReviewStatus status,

        Long productId,

        Long userId,

        Integer rating,

        int page,

        int size

    ) {

        reviewAccessService.requireActiveAdmin(adminId);

        validateFilters(
            productId,
            userId,
            rating
        );

        Pageable pageable =
            createPageable(page, size);

        Specification<ProductReview> specification =

            (root, query, cb) ->
                cb.conjunction();

        // Filter by review status

        if (status != null) {

            specification = specification.and(

                (root, query, cb) -> cb.equal(

                    root.get("status"),

                    status
                )
            );
        }

        // Filter by product

        if (productId != null) {

            specification = specification.and(

                (root, query, cb) -> cb.equal(

                    root.get("product").get("id"),

                    productId
                )
            );
        }

        // Filter by customer

        if (userId != null) {

            specification = specification.and(

                (root, query, cb) -> cb.equal(

                    root.get("user").get("id"),

                    userId
                )
            );
        }

        // Filter by rating

        if (rating != null) {

            specification = specification.and(

                (root, query, cb) -> cb.equal(

                    root.get("rating"),

                    rating
                )
            );
        }

        Page<ProductReview> reviews =
            reviewRepository.findAll(
                specification,
                pageable
            );

        return PageResponse.from(

            reviewQueryService.toAdminPage(reviews)
        );
    }

    // ==========================================
    // GET REVIEW DETAIL
    // ==========================================

    public AdminReviewResponse getReview(

        Long adminId,

        Long reviewId

    ) {

        reviewAccessService.requireActiveAdmin(adminId);

        ProductReview review = reviewRepository

            .findById(reviewId)

            .orElseThrow(() -> new ApiException(

                HttpStatus.NOT_FOUND,

                "REVIEW_NOT_FOUND",

                "Yorum bulunamadi."
            ));

        return reviewQueryService
            .toAdminResponse(review);
    }

    // ==========================================
    // PAGINATION
    // ==========================================

    private Pageable createPageable(

        int page,

        int size

    ) {

        if (page < 0 || size < 1 || size > 100) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_PAGINATION",

                "Gecersiz sayfalama parametreleri."
            );
        }

        return PageRequest.of(

            page,

            size,

            Sort.by(
                Sort.Direction.DESC,
                "createdAt",
                "id"
            )
        );
    }

    // ==========================================
    // VALIDATE FILTERS
    // ==========================================

    private void validateFilters(

        Long productId,

        Long userId,

        Integer rating

    ) {

        if (productId != null && productId <= 0) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_PRODUCT_ID",

                "Gecersiz urun ID."
            );
        }

        if (userId != null && userId <= 0) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_USER_ID",

                "Gecersiz kullanici ID."
            );
        }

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
    }
}