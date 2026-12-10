package babyshop.service;

import java.time.Instant;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.review.AdminReviewResponse;

import babyshop.entity.ProductReview;
import babyshop.entity.User;

import babyshop.enums.ProductStatus;
import babyshop.enums.ReviewStatus;

import babyshop.exception.ApiException;

import babyshop.repository.ProductReviewRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReviewModerationService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final ProductReviewRepository reviewRepository;

    private final ReviewAccessService reviewAccessService;

    private final ReviewQueryService reviewQueryService;

    // ==========================================
    // APPROVE REVIEW
    // ==========================================

    @Transactional
    public AdminReviewResponse approveReview(

        Long adminId,

        Long reviewId

    ) {

        User admin = reviewAccessService
            .requireActiveAdmin(adminId);

        ProductReview review =
            reviewAccessService.lockReview(reviewId);

        // Idempotent operation

        if (review.getStatus() == ReviewStatus.APPROVED) {

            return reviewQueryService
                .toAdminResponse(review);
        }

        requireStatus(
            review,
            ReviewStatus.PENDING
        );

        validateActiveProduct(review);

        review.setStatus(ReviewStatus.APPROVED);

        review.setRejectionReason(null);

        review.setPublishedAt(Instant.now());

        return saveModeration(review, admin);
    }

    // ==========================================
    // REJECT REVIEW
    // ==========================================

    @Transactional
    public AdminReviewResponse rejectReview(

        Long adminId,

        Long reviewId,

        String reason

    ) {

        User admin = reviewAccessService
            .requireActiveAdmin(adminId);

        ProductReview review =
            reviewAccessService.lockReview(reviewId);

        String normalizedReason =
            normalizeReason(reason);

        if (
            review.getStatus() == ReviewStatus.REJECTED

            && normalizedReason.equals(
                review.getRejectionReason()
            )
        ) {

            return reviewQueryService
                .toAdminResponse(review);
        }

        requireStatus(
            review,
            ReviewStatus.PENDING
        );

        review.setStatus(ReviewStatus.REJECTED);

        review.setRejectionReason(normalizedReason);

        review.setPublishedAt(null);

        return saveModeration(review, admin);
    }

    // ==========================================
    // HIDE REVIEW
    // ==========================================

    @Transactional
    public AdminReviewResponse hideReview(

        Long adminId,

        Long reviewId

    ) {

        User admin = reviewAccessService
            .requireActiveAdmin(adminId);

        ProductReview review =
            reviewAccessService.lockReview(reviewId);

        if (review.getStatus() == ReviewStatus.HIDDEN) {

            return reviewQueryService
                .toAdminResponse(review);
        }

        requireStatus(
            review,
            ReviewStatus.APPROVED
        );

        review.setStatus(ReviewStatus.HIDDEN);

        review.setPublishedAt(null);

        return saveModeration(review, admin);
    }

    // ==========================================
    // REPUBLISH REVIEW
    // ==========================================

    @Transactional
    public AdminReviewResponse republishReview(

        Long adminId,

        Long reviewId

    ) {

        User admin = reviewAccessService
            .requireActiveAdmin(adminId);

        ProductReview review =
            reviewAccessService.lockReview(reviewId);

        if (review.getStatus() == ReviewStatus.APPROVED) {

            return reviewQueryService
                .toAdminResponse(review);
        }

        requireStatus(
            review,
            ReviewStatus.HIDDEN
        );

        validateActiveProduct(review);

        review.setStatus(ReviewStatus.APPROVED);

        review.setRejectionReason(null);

        review.setPublishedAt(Instant.now());

        return saveModeration(review, admin);
    }

    // ==========================================
    // REOPEN REJECTED REVIEW
    // ==========================================

    @Transactional
    public AdminReviewResponse reopenReview(

        Long adminId,

        Long reviewId

    ) {

        User admin = reviewAccessService
            .requireActiveAdmin(adminId);

        ProductReview review =
            reviewAccessService.lockReview(reviewId);

        if (review.getStatus() == ReviewStatus.PENDING) {

            return reviewQueryService
                .toAdminResponse(review);
        }

        requireStatus(
            review,
            ReviewStatus.REJECTED
        );

        review.setStatus(ReviewStatus.PENDING);

        review.setRejectionReason(null);

        review.setPublishedAt(null);

        return saveModeration(review, admin);
    }

    // ==========================================
    // SAVE MODERATION
    // ==========================================

    private AdminReviewResponse saveModeration(

        ProductReview review,

        User admin

    ) {

        review.setModeratedBy(admin);

        review.setModeratedAt(Instant.now());

        ProductReview savedReview =
            reviewRepository.saveAndFlush(review);

        return reviewQueryService
            .toAdminResponse(savedReview);
    }

    // ==========================================
    // VALIDATE STATUS
    // ==========================================

    private void requireStatus(

        ProductReview review,

        ReviewStatus expectedStatus

    ) {

        if (review.getStatus() != expectedStatus) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "INVALID_REVIEW_STATUS_TRANSITION",

                "Bu yorum mevcut durumunda "
                + "istenen isleme uygun degil."

            );
        }
    }

    // ==========================================
    // VALIDATE PRODUCT
    // ==========================================

    private void validateActiveProduct(
        ProductReview review
    ) {

        if (
            review.getProduct().getStatus()
                != ProductStatus.ACTIVE
        ) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "PRODUCT_NOT_ACTIVE",

                "Aktif olmayan urunun yorumu yayinlanamaz."

            );
        }
    }

    // ==========================================
    // NORMALIZE REJECTION REASON
    // ==========================================

    private String normalizeReason(
        String reason
    ) {

        if (reason == null || reason.isBlank()) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "REJECTION_REASON_REQUIRED",

                "Yorum reddetme nedeni zorunludur."

            );
        }

        String normalized = reason.strip();

        if (normalized.length() > 500) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_REJECTION_REASON",

                "Reddetme nedeni en fazla "
                + "500 karakter olabilir."

            );
        }

        return normalized;
    }
}