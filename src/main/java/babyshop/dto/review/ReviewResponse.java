package babyshop.dto.review;

import java.time.Instant;
import java.util.List;

public record ReviewResponse(

    Long id,

    Long productId,

    String customerName,

    int rating,

    String title,

    String comment,

    long helpfulCount,

    long unhelpfulCount,

    Boolean myVote,

    List<ReviewImageResponse> images,

    ReviewReplyResponse reply,

    Instant publishedAt,

    Instant updatedAt

) {}