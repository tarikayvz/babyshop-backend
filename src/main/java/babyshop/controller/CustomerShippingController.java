package babyshop.controller;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.shipping.ShippingOptionsResponse;
import babyshop.dto.shipping.ShippingQuoteResponse;

import babyshop.exception.ApiException;

import babyshop.service.CustomerShippingService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/shipping")
@RequiredArgsConstructor
public class CustomerShippingController {

    private final CustomerShippingService shippingService;

    // ==========================================
    // GET SHIPPING OPTIONS
    // ==========================================

    @GetMapping("/options")
    public ShippingOptionsResponse getShippingOptions(

            @AuthenticationPrincipal Jwt jwt
    ) {

        Long userId = getUserId(jwt);

        return shippingService.getShippingOptions(
                userId
        );
    }

    // ==========================================
    // GET SELECTED SHIPPING QUOTE
    // ==========================================

    @GetMapping("/options/{methodId}")
    public ShippingQuoteResponse getShippingQuote(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long methodId
    ) {

        Long userId = getUserId(jwt);

        return shippingService.getShippingQuote(

            userId,

            methodId
        );
    }

    // ==========================================
    // AUTHENTICATED USER
    // ==========================================

    private Long getUserId(Jwt jwt) {

        if (jwt == null) {

            throw unauthorized();
        }

        try {

            Long userId =
                    Long.valueOf(jwt.getSubject());

            if (userId <= 0) {

                throw unauthorized();
            }

            return userId;

        } catch (NumberFormatException exception) {

            throw unauthorized();
        }
    }

    private ApiException unauthorized() {

        return new ApiException(

            HttpStatus.UNAUTHORIZED,

            "INVALID_AUTHENTICATED_USER",

            "Gecerli kullanici kimligi bulunamadi"
        );
    }
}