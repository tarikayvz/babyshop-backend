package babyshop.controller;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.returns.CreateExchangeRequest;
import babyshop.dto.returns.ExchangeResponse;

import babyshop.exception.ApiException;

import babyshop.service.ReturnExchangeService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/returns/{returnId}/exchange")
@RequiredArgsConstructor
public class AdminReturnExchangeController {

    private final ReturnExchangeService exchangeService;

    // ==========================================
    // CREATE EXCHANGE
    // ==========================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExchangeResponse createExchange(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long returnId,

            @Valid @RequestBody
            CreateExchangeRequest request) {

        return exchangeService.createExchange(

                getAdminId(jwt),

                returnId,

                request
        );
    }

    // ==========================================
    // GET EXCHANGE
    // ==========================================

    @GetMapping
    public ExchangeResponse getExchange(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long returnId) {

        return exchangeService.getAdminExchange(

                getAdminId(jwt),

                returnId
        );
    }

    // ==========================================
    // COMPLETE EXCHANGE
    // ==========================================

    @PatchMapping("/complete")
    public ExchangeResponse completeExchange(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long returnId) {

        return exchangeService.completeExchange(

                getAdminId(jwt),

                returnId
        );
    }

    private Long getAdminId(Jwt jwt) {

        try {

            if (jwt == null) {

                throw new IllegalArgumentException();
            }

            Long adminId =
                    Long.valueOf(jwt.getSubject());

            if (adminId <= 0) {

                throw new IllegalArgumentException();
            }

            return adminId;

        } catch (IllegalArgumentException exception) {

            throw new ApiException(

                    HttpStatus.UNAUTHORIZED,

                    "INVALID_AUTHENTICATED_USER",

                    "Gecersiz kullanici kimligi"
            );
        }
    }
}