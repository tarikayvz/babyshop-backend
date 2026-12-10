package babyshop.controller;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.returns.ExchangeResponse;

import babyshop.exception.ApiException;

import babyshop.service.ReturnExchangeService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/returns/{returnId}/exchange")
@RequiredArgsConstructor
public class CustomerReturnExchangeController {

    private final ReturnExchangeService exchangeService;

    @GetMapping
    public ExchangeResponse getExchange(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long returnId) {

        return exchangeService.getCustomerExchange(

                getUserId(jwt),

                returnId
        );
    }

    private Long getUserId(Jwt jwt) {

        try {

            if (jwt == null) {

                throw new IllegalArgumentException();
            }

            Long userId =
                    Long.valueOf(jwt.getSubject());

            if (userId <= 0) {

                throw new IllegalArgumentException();
            }

            return userId;

        } catch (IllegalArgumentException exception) {

            throw new ApiException(

                    HttpStatus.UNAUTHORIZED,

                    "INVALID_AUTHENTICATED_USER",

                    "Gecersiz kullanici kimligi"
            );
        }
    }
}