package babyshop.dto.image;

import java.time.Instant;

public record ProductImageResponse(

    Long id,
    Long productId,
    String imageUrl,
    String altText,
    String contentType,
    long fileSize,
    boolean primaryImage,
    int sortOrder,
    Instant createdAt

) {}