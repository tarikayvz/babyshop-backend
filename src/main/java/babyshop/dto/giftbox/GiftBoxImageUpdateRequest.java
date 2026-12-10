package babyshop.dto.giftbox;

import jakarta.validation.constraints.*;

public record GiftBoxImageUpdateRequest(

    @Size(max = 255)
    String altText,

    @NotNull
    @PositiveOrZero
    Integer sortOrder

) {}