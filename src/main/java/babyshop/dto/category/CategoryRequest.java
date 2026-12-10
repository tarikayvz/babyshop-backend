package babyshop.dto.category;

import jakarta.validation.constraints.*;

public record CategoryRequest(

    @NotBlank(message = "Kategori adı zorunludur.")
    @Size(max = 100)
    String name,

    @Size(max = 1000)
    String description,
    @Size(max = 255)
    String seoTitle,
    @Size(max = 500)
    String seoDescription,

    @Size(max = 1000)
    String imageUrl,

    @Positive
    Long parentId,

    @NotNull
    @PositiveOrZero
    Integer sortOrder

) {}