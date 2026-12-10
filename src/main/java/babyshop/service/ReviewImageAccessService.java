package babyshop.service;

import org.springframework.core.io.Resource;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.ProductReview;
import babyshop.entity.ReviewImage;
import babyshop.entity.User;

import babyshop.enums.ProductStatus;
import babyshop.enums.ReviewStatus;
import babyshop.enums.UserRole;

import babyshop.exception.ApiException;

import babyshop.repository.ReviewImageRepository;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReviewImageAccessService {

    private static final String REVIEW_URL_PREFIX =
        "/api/review-images/";

    private final ReviewImageRepository imageRepository;

    private final UserRepository userRepository;

    private final FileStorageService fileStorageService;

    // ==========================================
    // LOAD IMAGE
    // ==========================================

    @Transactional(readOnly = true)
    public ImageContent loadImage(

        String fileName,

        Long currentUserId

    ) {

        String imageUrl =
            REVIEW_URL_PREFIX + fileName;

        fileStorageService.extractReviewFileName(
            imageUrl
        );

        ReviewImage image = imageRepository

            .findByImageUrl(imageUrl)

            .orElseThrow(this::imageNotFound);

        ProductReview review = image.getReview();

        validateAccess(
            review,
            currentUserId
        );

        Resource resource =
            fileStorageService.loadReviewImage(
                fileName
            );

        MediaType contentType =
            MediaType.parseMediaType(
                fileStorageService
                    .getImageContentType(fileName)
            );

        return new ImageContent(
            resource,
            contentType
        );
    }

    // ==========================================
    // ACCESS VALIDATION
    // ==========================================

    private void validateAccess(

        ProductReview review,

        Long currentUserId

    ) {

        if (review.getStatus() == ReviewStatus.DELETED) {

            throw imageNotFound();
        }

        // Public access

        if (
            review.getStatus() == ReviewStatus.APPROVED

            && review.getProduct().getStatus()
                == ProductStatus.ACTIVE
        ) {

            return;
        }

        // Private access requires authentication

        if (currentUserId == null) {

            throw imageNotFound();
        }

        User user = userRepository

            .findById(currentUserId)

            .orElseThrow(this::imageNotFound);

        if (!user.isActive()) {

            throw imageNotFound();
        }

        // Admin access

        if (user.getRole() == UserRole.ADMIN) {

            return;
        }

        // Review owner access

        if (

            user.getRole() == UserRole.CUSTOMER

            && review.getUser().getId()
                .equals(user.getId())

        ) {

            return;
        }

        throw imageNotFound();
    }

    // ==========================================
    // EXCEPTION
    // ==========================================

    private ApiException imageNotFound() {

        return new ApiException(
            HttpStatus.NOT_FOUND,
            "REVIEW_IMAGE_NOT_FOUND",
            "Yorum fotografi bulunamadi."
        );
    }

    // ==========================================
    // IMAGE CONTENT
    // ==========================================

    public record ImageContent(

        Resource resource,

        MediaType contentType

    ) {}
}