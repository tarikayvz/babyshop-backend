package babyshop.dto.review;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateReviewRequest(

    @NotNull
    @Min(1)
    @Max(5)
    Integer rating,

    @Size(max = 150)
    String title,

    @Size(max = 3000)
    String comment

) {}