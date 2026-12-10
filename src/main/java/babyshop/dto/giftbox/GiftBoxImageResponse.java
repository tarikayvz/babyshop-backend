package babyshop.dto.giftbox;

import java.time.Instant;

public record GiftBoxImageResponse(

    Long id,

    Long giftBoxId,

    String imageUrl,

    String altText,

    String contentType,

    long fileSize,

    boolean primaryImage,

    int sortOrder,

    Instant createdAt

) {}