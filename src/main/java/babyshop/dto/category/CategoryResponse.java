package babyshop.dto.category;

import java.time.Instant;

public record CategoryResponse(

    Long id,
    String name,
    String slug,
    String description,
    String seoTitle,
    String seoDescription,
    String imageUrl,
    Long parentId,
    boolean active,
    int sortOrder,
    Instant createdAt,
    Instant updatedAt

) {}