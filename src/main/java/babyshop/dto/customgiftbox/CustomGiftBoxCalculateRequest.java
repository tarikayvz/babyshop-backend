package babyshop.dto.customgiftbox;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public record CustomGiftBoxCalculateRequest(

    @NotEmpty
    @Size(max = 100)
    List<@NotNull @Valid CustomGiftBoxItemRequest> items

) {}