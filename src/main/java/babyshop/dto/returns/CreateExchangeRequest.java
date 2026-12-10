package babyshop.dto.returns;

import java.util.List;

import jakarta.validation.Valid;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateExchangeRequest(

        @NotNull
        @Positive
        Long carrierId,

        @NotBlank
        @Size(max = 150)
        @Pattern(regexp = "^[A-Za-z0-9_-]+$")
        String trackingNumber,

        @NotEmpty
        @Size(max = 100)
        List<@NotNull @Valid ExchangeItemRequest> items

) {
}