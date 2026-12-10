package babyshop.dto.review;

import java.time.Instant;

public record ReviewReplyResponse(

    Long id,

    String message,

    Instant createdAt,

    Instant updatedAt

) {}