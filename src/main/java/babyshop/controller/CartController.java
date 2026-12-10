package babyshop.controller;

import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.cart.AddProductToCartRequest;
import babyshop.dto.cart.AddGiftBoxToCartRequest;
import babyshop.dto.cart.AddCustomGiftBoxToCartRequest;
import babyshop.dto.cart.UpdateCartItemQuantityRequest;
import babyshop.dto.cart.UpdateCustomGiftBoxRequest;
import babyshop.dto.cart.CartResponse;

import babyshop.exception.ApiException;

import babyshop.service.CartService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/cart")
@RequiredArgsConstructor
public class CartController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final CartService cartService;

    // ==========================================
    // GET CART
    // ==========================================

    @GetMapping
    public ResponseEntity<CartResponse> getCart(

            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(

            cartService.getCart(getUserId(jwt))
        );
    }

    // ==========================================
    // GET ITEM COUNT
    // ==========================================

    @GetMapping("/count")
    public ResponseEntity<Map<String, Long>> getItemCount(

            @AuthenticationPrincipal Jwt jwt) {

        long count = cartService.getItemCount(

                getUserId(jwt)
        );

        return ResponseEntity.ok(

            Map.of("itemCount", count)
        );
    }

    // ==========================================
    // ADD PRODUCT
    // ==========================================

    @PostMapping("/products")
    public ResponseEntity<Map<String, Long>> addProduct(

            @AuthenticationPrincipal Jwt jwt,

            @Valid @RequestBody
            AddProductToCartRequest request) {

        Long cartItemId = cartService.addProduct(

                getUserId(jwt),

                request
        );

        return ResponseEntity.ok(

            Map.of("cartItemId", cartItemId)
        );
    }

    // ==========================================
    // ADD READY GIFT BOX
    // ==========================================

    @PostMapping("/gift-boxes")
    public ResponseEntity<Map<String, Long>> addGiftBox(

            @AuthenticationPrincipal Jwt jwt,

            @Valid @RequestBody
            AddGiftBoxToCartRequest request) {

        Long cartItemId = cartService.addGiftBox(

                getUserId(jwt),

                request
        );

        return ResponseEntity.ok(

            Map.of("cartItemId", cartItemId)
        );
    }

    // ==========================================
    // ADD CUSTOM GIFT BOX
    // ==========================================

    @PostMapping("/custom-gift-boxes")
    public ResponseEntity<Map<String, Long>>
            addCustomGiftBox(

                @AuthenticationPrincipal Jwt jwt,

                @Valid @RequestBody
                AddCustomGiftBoxToCartRequest request) {

        Long cartItemId = cartService.addCustomGiftBox(

                getUserId(jwt),

                request
        );

        return ResponseEntity

                .status(HttpStatus.CREATED)

                .body(Map.of("cartItemId", cartItemId));
    }

    // ==========================================
    // UPDATE ITEM QUANTITY
    // ==========================================

    @PatchMapping("/items/{cartItemId}/quantity")
    public ResponseEntity<Void> updateQuantity(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long cartItemId,

            @Valid @RequestBody
            UpdateCartItemQuantityRequest request) {

        cartService.updateItemQuantity(

            getUserId(jwt),

            cartItemId,

            request
        );

        return ResponseEntity.noContent().build();
    }

    // ==========================================
    // UPDATE CUSTOM GIFT BOX
    // ==========================================

    @PutMapping("/items/{cartItemId}/components")
    public ResponseEntity<Void> updateCustomGiftBox(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long cartItemId,

            @Valid @RequestBody
            UpdateCustomGiftBoxRequest request) {

        cartService.updateCustomGiftBox(

            getUserId(jwt),

            cartItemId,

            request
        );

        return ResponseEntity.noContent().build();
    }

    // ==========================================
    // REMOVE CART ITEM
    // ==========================================

    @DeleteMapping("/items/{cartItemId}")
    public ResponseEntity<Void> removeItem(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long cartItemId) {

        cartService.removeItem(

            getUserId(jwt),

            cartItemId
        );

        return ResponseEntity.noContent().build();
    }

    // ==========================================
    // CLEAR CART
    // ==========================================

    @DeleteMapping
    public ResponseEntity<Void> clearCart(

            @AuthenticationPrincipal Jwt jwt) {

        cartService.clearCart(getUserId(jwt));

        return ResponseEntity.noContent().build();
    }

    // ==========================================
    // GET AUTHENTICATED USER ID
    // ==========================================

    private Long getUserId(Jwt jwt) {

        if (jwt == null) {

            throw new ApiException(

                HttpStatus.UNAUTHORIZED,

                "UNAUTHORIZED",

                "Kimlik doğrulaması gerekli."
            );
        }

        try {

            Long userId = Long.valueOf(jwt.getSubject());

            if (userId <= 0) {

                throw new NumberFormatException();
            }

            return userId;

        } catch (NumberFormatException exception) {

            throw new ApiException(

                HttpStatus.UNAUTHORIZED,

                "INVALID_AUTHENTICATED_USER",

                "Geçersiz kullanıcı bilgisi."
            );
        }
    }
}