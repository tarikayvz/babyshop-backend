package babyshop.dto.review;

import java.time.Instant;
import java.util.List;

import babyshop.enums.ReviewStatus;

public record CustomerReviewResponse(

    Long id,

    Long productId,

    String productName,

    int rating,

    String title,

    String comment,

    ReviewStatus status,

    String rejectionReason,

    long helpfulCount,

    long unhelpfulCount,

    boolean editable,

    boolean deletable,

    List<ReviewImageResponse> images,

    ReviewReplyResponse reply,

    Instant publishedAt,

    Instant createdAt,

    Instant updatedAt

) {}