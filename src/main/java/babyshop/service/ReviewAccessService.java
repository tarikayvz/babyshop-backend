package babyshop.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.ProductReview;
import babyshop.entity.User;

import babyshop.enums.ReviewStatus;
import babyshop.enums.UserRole;

import babyshop.exception.ApiException;

import babyshop.repository.ProductReviewRepository;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReviewAccessService {

    private final UserRepository userRepository;

    private final ProductReviewRepository reviewRepository;

    // ==========================================
    // ACTIVE CUSTOMER
    // ==========================================

    public User requireActiveCustomer(Long userId) {

        User user = userRepository.findById(userId)

            .orElseThrow(() -> new ApiException(
                HttpStatus.UNAUTHORIZED,
                "USER_NOT_FOUND",
                "Kullanici bulunamadi."
            ));

        validateCustomer(user);

        return user;
    }

    // ==========================================
    // CUSTOMER LOCK
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public User lockActiveCustomer(Long userId) {

        User user = userRepository.findByIdForUpdate(userId)

            .orElseThrow(() -> new ApiException(
                HttpStatus.UNAUTHORIZED,
                "USER_NOT_FOUND",
                "Kullanici bulunamadi."
            ));

        validateCustomer(user);

        return user;
    }

    // ==========================================
    // ACTIVE ADMIN
    // ==========================================

    public User requireActiveAdmin(Long adminId) {

        User admin = userRepository.findById(adminId)

            .orElseThrow(() -> new ApiException(
                HttpStatus.UNAUTHORIZED,
                "USER_NOT_FOUND",
                "Kullanici bulunamadi."
            ));

        if (!admin.isActive()
                || admin.getRole() != UserRole.ADMIN) {

            throw new ApiException(
                HttpStatus.FORBIDDEN,
                "ADMIN_ACCESS_DENIED",
                "Admin erisimi gerekli."
            );
        }

        return admin;
    }

    // ==========================================
    // CUSTOMER REVIEW ACCESS
    // ==========================================

    public ProductReview requireCustomerReview(
        Long userId,
        Long reviewId
    ) {

        ProductReview review = reviewRepository

            .findByIdAndUserId(reviewId, userId)

            .orElseThrow(this::reviewNotFound);

        validateNotDeleted(review);

        return review;
    }

    // ==========================================
    // CUSTOMER REVIEW LOCK
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public ProductReview lockCustomerReview(
        Long userId,
        Long reviewId
    ) {

        ProductReview review = reviewRepository

            .findByIdAndUserIdForUpdate(
                reviewId,
                userId
            )

            .orElseThrow(this::reviewNotFound);

        validateNotDeleted(review);

        return review;
    }

    // ==========================================
    // REVIEW LOCK
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public ProductReview lockReview(Long reviewId) {

        return reviewRepository

            .findByIdForUpdate(reviewId)

            .orElseThrow(this::reviewNotFound);
    }

    // ==========================================
    // VALIDATION
    // ==========================================

    private void validateCustomer(User user) {

        if (!user.isActive()
                || user.getRole() != UserRole.CUSTOMER) {

            throw new ApiException(
                HttpStatus.FORBIDDEN,
                "CUSTOMER_ACCESS_DENIED",
                "Aktif musteri hesabi gerekli."
            );
        }
    }

    private void validateNotDeleted(
        ProductReview review
    ) {

        if (review.getStatus() == ReviewStatus.DELETED) {
            throw reviewNotFound();
        }
    }

    private ApiException reviewNotFound() {

        return new ApiException(
            HttpStatus.NOT_FOUND,
            "REVIEW_NOT_FOUND",
            "Degerlendirme bulunamadi."
        );
    }
    public ProductReview requirePublishedReview(
    	    Long reviewId
    	) {

    	    return reviewRepository
    	        .findById(reviewId)
    	        .filter(ProductReview::isPublished)
    	        .orElseThrow(() -> new ApiException(
    	            HttpStatus.NOT_FOUND,
    	            "REVIEW_NOT_FOUND",
    	            "Yorum bulunamadi."
    	        ));
    	}
}