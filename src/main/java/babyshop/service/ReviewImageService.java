package babyshop.service;

import java.util.List;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import org.springframework.web.multipart.MultipartFile;

import babyshop.dto.image.StoredFile;

import babyshop.dto.review.ReviewImageResponse;

import babyshop.entity.ProductReview;
import babyshop.entity.ReviewImage;

import babyshop.enums.ProductStatus;
import babyshop.enums.ReviewStatus;

import babyshop.exception.ApiException;

import babyshop.mapper.ReviewImageMapper;

import babyshop.repository.ProductReviewRepository;
import babyshop.repository.ReviewImageRepository;
import babyshop.repository.ReviewVoteRepository;
import babyshop.repository.ReviewReplyRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReviewImageService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final int MAX_IMAGES = 5;

    private static final int MAX_ALT_TEXT_LENGTH = 255;

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final ReviewImageRepository imageRepository;

    private final ProductReviewRepository reviewRepository;

    private final ReviewVoteRepository voteRepository;

    private final ReviewReplyRepository replyRepository;

    private final ReviewAccessService reviewAccessService;

    private final FileStorageService fileStorageService;

    private final FileTransactionService fileTransactionService;

    private final ReviewImageMapper imageMapper;

    // ==========================================
    // UPLOAD IMAGE
    // ==========================================

    @Transactional
    public ReviewImageResponse uploadImage(

        Long userId,

        Long reviewId,

        MultipartFile file,

        String altText

    ) {

        reviewAccessService.lockActiveCustomer(userId);

        ProductReview review = reviewAccessService
            .lockCustomerReview(
                userId,
                reviewId
            );

        validateEditableReview(review);

        String normalizedAltText =
            normalizeAltText(altText);

        List<ReviewImage> existingImages =
            imageRepository
                .findByReviewIdOrderBySortOrderAscIdAsc(
                    reviewId
                );

        if (existingImages.size() >= MAX_IMAGES) {

            throw new ApiException(
                HttpStatus.CONFLICT,
                "REVIEW_IMAGE_LIMIT_EXCEEDED",
                "Bir yoruma en fazla 5 fotograf eklenebilir."
            );
        }

        int nextSortOrder = existingImages.stream()

            .mapToInt(ReviewImage::getSortOrder)

            .max()

            .orElse(-1) + 1;

        // Store physical file

        StoredFile storedFile =
            fileStorageService.storeReviewImage(file);

        // Delete file if database transaction fails

        try {

            fileTransactionService
                .deleteReviewImageOnRollback(
                    storedFile.fileName()
                );

        } catch (RuntimeException e) {

            fileStorageService
                .deleteReviewImageQuietly(
                    storedFile.fileName()
                );

            throw e;
        }

        ReviewImage image = new ReviewImage();

        image.setReview(review);

        image.setImageUrl(storedFile.imageUrl());

        image.setAltText(normalizedAltText);

        image.setSortOrder(nextSortOrder);

        ReviewImage savedImage =
            imageRepository.saveAndFlush(image);

        resetModeration(review);

        return imageMapper.toResponse(savedImage);
    }

    // ==========================================
    // GET MY REVIEW IMAGES
    // ==========================================

    @Transactional(readOnly = true)
    public List<ReviewImageResponse> getImages(

        Long userId,

        Long reviewId

    ) {

        reviewAccessService
            .requireActiveCustomer(userId);

        reviewAccessService
            .requireCustomerReview(
                userId,
                reviewId
            );

        return imageRepository

            .findByReviewIdOrderBySortOrderAscIdAsc(
                reviewId
            )

            .stream()

            .map(imageMapper::toResponse)

            .toList();
    }

    // ==========================================
    // DELETE IMAGE
    // ==========================================

    @Transactional
    public void deleteImage(

        Long userId,

        Long reviewId,

        Long imageId

    ) {

        reviewAccessService.lockActiveCustomer(userId);

        ProductReview review = reviewAccessService
            .lockCustomerReview(
                userId,
                reviewId
            );

        validateEditableReview(review);

        ReviewImage image = imageRepository

            .findByIdAndReviewId(
                imageId,
                reviewId
            )

            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "REVIEW_IMAGE_NOT_FOUND",
                "Yorum fotografi bulunamadi."
            ));

        String fileName = fileStorageService

            .extractReviewFileName(
                image.getImageUrl()
            );

        // Schedule physical file deletion

        fileTransactionService

            .deleteReviewImageAfterCommit(
                fileName
            );

        // Delete database record

        imageRepository.delete(image);

        imageRepository.flush();

        // Reorder remaining images

        reorderImages(reviewId);

        // Send review back to moderation

        resetModeration(review);
    }

    // ==========================================
    // DELETE ALL REVIEW IMAGES
    // ==========================================

    @Transactional(
        propagation =
            org.springframework.transaction.annotation
                .Propagation.MANDATORY
    )
    public void deleteAllImages(Long reviewId) {

        // Caller must hold the review lock

        List<ReviewImage> images =
            imageRepository
                .findByReviewIdOrderBySortOrderAscIdAsc(
                    reviewId
                );

        if (images.isEmpty()) {

            return;
        }

        for (ReviewImage image : images) {

            String fileName =
                fileStorageService
                    .extractReviewFileName(
                        image.getImageUrl()
                    );

            fileTransactionService

                .deleteReviewImageAfterCommit(
                    fileName
                );
        }

        imageRepository.deleteAll(images);

        imageRepository.flush();
    }

    // ==========================================
    // REORDER IMAGES
    // ==========================================

    private void reorderImages(Long reviewId) {

        List<ReviewImage> images =
            imageRepository
                .findByReviewIdOrderBySortOrderAscIdAsc(
                    reviewId
                );

        for (int i = 0; i < images.size(); i++) {

            images.get(i).setSortOrder(i);
        }

        imageRepository.saveAll(images);
    }

    // ==========================================
    // RESET MODERATION
    // ==========================================

    private void resetModeration(
        ProductReview review
    ) {

        review.setStatus(ReviewStatus.PENDING);

        review.setRejectionReason(null);

        review.setModeratedBy(null);

        review.setModeratedAt(null);

        review.setPublishedAt(null);

        review.setUpdatedAt(
            java.time.Instant.now()
        );

        voteRepository.deleteByReviewId(
            review.getId()
        );

        replyRepository.deleteByReviewId(
            review.getId()
        );

        reviewRepository.saveAndFlush(review);
    }

    // ==========================================
    // VALIDATE EDITABLE REVIEW
    // ==========================================

    private void validateEditableReview(
        ProductReview review
    ) {

        if (!review.isEditable()) {

            throw new ApiException(
                HttpStatus.CONFLICT,
                "REVIEW_NOT_EDITABLE",
                "Bu degerlendirme duzenlenemez."
            );
        }

        if (
            review.getProduct().getStatus()
                != ProductStatus.ACTIVE
        ) {

            throw new ApiException(
                HttpStatus.CONFLICT,
                "PRODUCT_NOT_ACTIVE",
                "Aktif olmayan urunun yorumu duzenlenemez."
            );
        }
    }

    // ==========================================
    // NORMALIZE ALT TEXT
    // ==========================================

    private String normalizeAltText(
        String altText
    ) {

        if (altText == null || altText.isBlank()) {

            return null;
        }

        String normalized = altText.strip();

        if (
            normalized.length()
                > MAX_ALT_TEXT_LENGTH
        ) {

            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_ALT_TEXT",
                "Fotograf aciklamasi en fazla 255 karakter olabilir."
            );
        }

        return normalized;
    }
}