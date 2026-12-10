package babyshop.dto.cart;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import babyshop.dto.customgiftbox.CustomGiftBoxItemRequest;

public record AddCustomGiftBoxToCartRequest(

    @NotEmpty
    @Size(max = 100)
    List<@NotNull @Valid CustomGiftBoxItemRequest> items,

    @NotNull
    @Min(1)
    @Max(100)
    Integer quantity

) {}