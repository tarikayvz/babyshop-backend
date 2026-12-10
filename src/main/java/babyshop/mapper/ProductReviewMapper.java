package babyshop.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import babyshop.dto.review.AdminReviewResponse;
import babyshop.dto.review.CustomerReviewResponse;
import babyshop.dto.review.ReviewImageResponse;
import babyshop.dto.review.ReviewResponse;

import babyshop.entity.ProductReview;
import babyshop.entity.ReviewImage;
import babyshop.entity.ReviewReply;
import babyshop.entity.User;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ProductReviewMapper {

    private final ReviewImageMapper imageMapper;

    private final ReviewReplyMapper replyMapper;

    // ==========================================
    // PUBLIC RESPONSE
    // ==========================================

    public ReviewResponse toResponse(

        ProductReview review,

        List<ReviewImage> images,

        ReviewReply reply,

        long helpfulCount,

        long unhelpfulCount,

        Boolean myVote

    ) {

        return new ReviewResponse(

            review.getId(),

            review.getProduct().getId(),

            maskCustomerName(review.getUser()),

            review.getRating(),

            review.getTitle(),

            review.getComment(),

            helpfulCount,

            unhelpfulCount,

            myVote,

            mapImages(images),

            replyMapper.toResponse(reply),

            review.getPublishedAt(),

            review.getUpdatedAt()
        );
    }

    // ==========================================
    // CUSTOMER RESPONSE
    // ==========================================

    public CustomerReviewResponse toCustomerResponse(

        ProductReview review,

        List<ReviewImage> images,

        ReviewReply reply,

        long helpfulCount,

        long unhelpfulCount

    ) {

        return new CustomerReviewResponse(

            review.getId(),

            review.getProduct().getId(),

            review.getProduct().getName(),

            review.getRating(),

            review.getTitle(),

            review.getComment(),

            review.getStatus(),

            review.getRejectionReason(),

            helpfulCount,

            unhelpfulCount,

            review.isEditable(),

            !review.isDeleted(),

            mapImages(images),

            replyMapper.toResponse(reply),

            review.getPublishedAt(),

            review.getCreatedAt(),

            review.getUpdatedAt()
        );
    }

    // ==========================================
    // ADMIN RESPONSE
    // ==========================================

    public AdminReviewResponse toAdminResponse(

        ProductReview review,

        List<ReviewImage> images,

        ReviewReply reply,

        long helpfulCount,

        long unhelpfulCount

    ) {

        return new AdminReviewResponse(

            review.getId(),

            review.getUser().getId(),

            getFullName(review.getUser()),

            review.getUser().getEmail(),

            review.getProduct().getId(),

            review.getProduct().getName(),

            review.getRating(),

            review.getTitle(),

            review.getComment(),

            review.getStatus(),

            review.getRejectionReason(),

            review.getModeratedBy() == null
                ? null
                : review.getModeratedBy().getId(),

            review.getModeratedAt(),

            helpfulCount,

            unhelpfulCount,

            review.isModeratable(),

            mapImages(images),

            replyMapper.toResponse(reply),

            review.getPublishedAt(),

            review.getDeletedAt(),

            review.getCreatedAt(),

            review.getUpdatedAt()
        );
    }

    // ==========================================
    // IMAGE MAPPING
    // ==========================================

    private List<ReviewImageResponse> mapImages(
        List<ReviewImage> images
    ) {

        if (images == null || images.isEmpty()) {
            return List.of();
        }

        return images.stream()

            .map(imageMapper::toResponse)

            .toList();
    }

    // ==========================================
    // CUSTOMER PRIVACY
    // ==========================================

    private String maskCustomerName(User user) {

        String firstName = user.getFirstName();

        String lastName = user.getLastName();

        if (
            firstName == null ||
            firstName.isBlank()
        ) {
            return "Musteri";
        }

        if (
            lastName == null ||
            lastName.isBlank()
        ) {
            return firstName.trim();
        }

        return firstName.trim()
            + " "
            + lastName.trim().substring(0, 1)
            + ".";
    }

    private String getFullName(User user) {

        String firstName =
            user.getFirstName() == null
                ? ""
                : user.getFirstName();

        String lastName =
            user.getLastName() == null
                ? ""
                : user.getLastName();

        return (firstName + " " + lastName).trim();
    }
}