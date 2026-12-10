package babyshop.dto.promotion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ApplyCouponRequest(

    @NotBlank
    @Size(min = 3, max = 50)
    String code

) {}