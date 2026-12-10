package babyshop.dto.review;

import java.time.Instant;

public record ReviewImageResponse(

    Long id,

    String imageUrl,

    String altText,

    int sortOrder,

    Instant createdAt

) {}