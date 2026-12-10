package babyshop.dto.review;

import java.time.Instant;
import java.util.List;

import babyshop.enums.ReviewStatus;

public record AdminReviewResponse(

    Long id,

    Long userId,

    String customerName,

    String customerEmail,

    Long productId,

    String productName,

    int rating,

    String title,

    String comment,

    ReviewStatus status,

    String rejectionReason,

    Long moderatedById,

    Instant moderatedAt,

    long helpfulCount,

    long unhelpfulCount,

    boolean moderatable,

    List<ReviewImageResponse> images,

    ReviewReplyResponse reply,

    Instant publishedAt,

    Instant deletedAt,

    Instant createdAt,

    Instant updatedAt

) {}