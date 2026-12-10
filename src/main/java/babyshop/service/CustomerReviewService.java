package babyshop.service;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.common.PageResponse;
import babyshop.dto.review.CreateReviewRequest;
import babyshop.dto.review.UpdateReviewRequest;
import babyshop.dto.review.CustomerReviewResponse;

import babyshop.entity.Product;
import babyshop.entity.ProductReview;
import babyshop.entity.User;

import babyshop.enums.ProductStatus;
import babyshop.enums.ReviewStatus;

import babyshop.exception.ApiException;

import babyshop.mapper.ProductReviewMapper;

import babyshop.repository.ProductRepository;
import babyshop.repository.ProductReviewRepository;

import babyshop.repository.ReviewVoteRepository;
import babyshop.repository.ReviewReplyRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CustomerReviewService {

    private final ProductRepository productRepository;

    private final ProductReviewRepository reviewRepository;

    private final ReviewImageService reviewImageService;

    private final ReviewVoteRepository voteRepository;

    private final ReviewReplyRepository replyRepository;

    private final ReviewAccessService reviewAccessService;

    private final ReviewQueryService reviewQueryService;

    private final ProductReviewMapper reviewMapper;

    // ==========================================
    // CREATE REVIEW
    // ==========================================

    @Transactional
    public CustomerReviewResponse createReview(
        Long userId,
        CreateReviewRequest request
    ) {

        User customer = reviewAccessService
            .lockActiveCustomer(userId);

        Product product = productRepository

            .findByIdForUpdate(request.productId())

            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "PRODUCT_NOT_FOUND",
                "Urun bulunamadi."
            ));

        validateActiveProduct(product);

        validateRating(request.rating());

        ProductReview review = reviewRepository

            .findByUserIdAndProductIdForUpdate(
                userId,
                product.getId()
            )

            .orElse(null);

        if (review != null) {

            if (!review.isDeleted()) {

                throw new ApiException(
                    HttpStatus.CONFLICT,
                    "REVIEW_ALREADY_EXISTS",
                    "Bu urun icin zaten bir degerlendirmeniz var."
                );
            }

            // Reuse previously deleted review

            clearReviewRelations(review.getId());

            review.setDeletedAt(null);

        } else {

            review = new ProductReview();

            review.setUser(customer);

            review.setProduct(product);
        }

        review.setRating(request.rating());

        review.setTitle(
            normalizeText(request.title())
        );

        review.setComment(
            normalizeText(request.comment())
        );

        resetModeration(review);

        ProductReview savedReview =
            reviewRepository.saveAndFlush(review);

        return reviewMapper.toCustomerResponse(
            savedReview,
            List.of(),
            null,
            0L,
            0L
        );
    }

    // ==========================================
    // UPDATE REVIEW
    // ==========================================

    @Transactional
    public CustomerReviewResponse updateReview(
        Long userId,
        Long reviewId,
        UpdateReviewRequest request
    ) {

        reviewAccessService.lockActiveCustomer(userId);

        ProductReview review = reviewAccessService

            .lockCustomerReview(
                userId,
                reviewId
            );

        if (!review.isEditable()) {

            throw new ApiException(
                HttpStatus.CONFLICT,
                "REVIEW_NOT_EDITABLE",
                "Bu degerlendirme duzenlenemez."
            );
        }

        validateActiveProduct(review.getProduct());

        validateRating(request.rating());

        String title = normalizeText(request.title());

        String comment = normalizeText(request.comment());

        // Ignore unchanged requests

        boolean unchanged =

            review.getRating() == request.rating()

            && java.util.Objects.equals(
                review.getTitle(),
                title
            )

            && java.util.Objects.equals(
                review.getComment(),
                comment
            );

        if (unchanged) {

            return reviewQueryService
                .toCustomerResponse(review);
        }

        review.setRating(request.rating());

        review.setTitle(title);

        review.setComment(comment);

        resetModeration(review);

        // Previous votes and replies belong
        // to the previous review content.

        voteRepository.deleteByReviewId(reviewId);

        replyRepository.deleteByReviewId(reviewId);

        ProductReview savedReview =
            reviewRepository.saveAndFlush(review);

        return reviewQueryService
            .toCustomerResponse(savedReview);
    }

    // ==========================================
    // DELETE REVIEW - SOFT DELETE
    // ==========================================

    @Transactional
    public void deleteReview(
        Long userId,
        Long reviewId
    ) {

        reviewAccessService.lockActiveCustomer(userId);

        ProductReview review = reviewRepository

            .findByIdAndUserIdForUpdate(
                reviewId,
                userId
            )

            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "REVIEW_NOT_FOUND",
                "Degerlendirme bulunamadi."
            ));

        // Idempotent deletion

        if (review.isDeleted()) {
            return;
        }

        review.setStatus(ReviewStatus.DELETED);

        review.setDeletedAt(Instant.now());

        review.setPublishedAt(null);

        clearReviewRelations(reviewId);

        reviewRepository.saveAndFlush(review);
    }

    // ==========================================
    // GET MY REVIEWS
    // ==========================================

    @Transactional(readOnly = true)
    public PageResponse<CustomerReviewResponse> getMyReviews(
        Long userId,
        ReviewStatus status,
        int page,
        int size
    ) {

        reviewAccessService.requireActiveCustomer(userId);

        Pageable pageable = createPageable(page, size);

        Page<ProductReview> reviews;

        if (status == ReviewStatus.DELETED) {

            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_REVIEW_STATUS",
                "Silinen yorumlar listelenemez."
            );
        }

        if (status == null) {

            reviews = reviewRepository

                .findByUserIdAndStatusNot(
                    userId,
                    ReviewStatus.DELETED,
                    pageable
                );

        } else {

            reviews = reviewRepository

                .findByUserIdAndStatus(
                    userId,
                    status,
                    pageable
                );
        }

        return PageResponse.from(
            reviewQueryService.toCustomerPage(reviews)
        );
    }

    // ==========================================
    // GET MY REVIEW DETAIL
    // ==========================================

    @Transactional(readOnly = true)
    public CustomerReviewResponse getMyReview(
        Long userId,
        Long reviewId
    ) {

        reviewAccessService.requireActiveCustomer(userId);

        ProductReview review = reviewAccessService

            .requireCustomerReview(
                userId,
                reviewId
            );

        return reviewQueryService
            .toCustomerResponse(review);
    }

    // ==========================================
    // GET MY REVIEW BY PRODUCT
    // ==========================================

    @Transactional(readOnly = true)
    public CustomerReviewResponse getMyProductReview(
        Long userId,
        Long productId
    ) {

        reviewAccessService.requireActiveCustomer(userId);

        ProductReview review = reviewRepository

            .findByUserIdAndProductId(
                userId,
                productId
            )

            .filter(item -> !item.isDeleted())

            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "REVIEW_NOT_FOUND",
                "Bu urune ait degerlendirmeniz bulunamadi."
            ));

        return reviewQueryService
            .toCustomerResponse(review);
    }

    // ==========================================
    // RESET MODERATION
    // ==========================================

    private void resetModeration(ProductReview review) {

        review.setStatus(ReviewStatus.PENDING);

        review.setRejectionReason(null);

        review.setModeratedBy(null);

        review.setModeratedAt(null);

        review.setPublishedAt(null);
    }

    // ==========================================
    // CLEAR REVIEW RELATIONS
    // ==========================================
    private void clearReviewRelations(Long reviewId) {

        // Delete image records and physical files

        reviewImageService.deleteAllImages(reviewId);

        // Delete review votes

        voteRepository.deleteByReviewId(reviewId);

        // Delete store reply

        replyRepository.deleteByReviewId(reviewId);
    }

    // ==========================================
    // PRODUCT VALIDATION
    // ==========================================

    private void validateActiveProduct(Product product) {

        if (product.getStatus() != ProductStatus.ACTIVE) {

            throw new ApiException(
                HttpStatus.CONFLICT,
                "PRODUCT_NOT_ACTIVE",
                "Aktif olmayan urun degerlendirilemez."
            );
        }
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
    // RATING VALIDATION
    // ==========================================

    private void validateRating(Integer rating) {

        if (rating == null || rating < 1 || rating > 5) {

            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_RATING",
                "Puan 1 ile 5 arasinda olmalidir."
            );
        }
    }

    // ==========================================
    // TEXT NORMALIZATION
    // ==========================================

    private String normalizeText(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.strip();
    }
}