package babyshop.controller;

import java.util.List;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.returns.ReturnHistoryResponse;
import babyshop.dto.returns.AdminReturnHistoryResponse;

import babyshop.exception.ApiException;

import babyshop.service.ReturnHistoryQueryService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class ReturnHistoryController {

    private final ReturnHistoryQueryService
            historyService;

    // ==========================================
    // CUSTOMER HISTORY
    // ==========================================

    @GetMapping(
            "/api/customer/returns/{returnId}/history"
    )
    public List<ReturnHistoryResponse> getCustomerHistory(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long returnId) {

        return historyService.getCustomerHistory(

                getUserId(jwt),

                returnId
        );
    }

    // ==========================================
    // ADMIN HISTORY
    // ==========================================

    @GetMapping(
            "/api/admin/returns/{returnId}/history"
    )
    public List<AdminReturnHistoryResponse> getAdminHistory(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long returnId) {

        return historyService.getAdminHistory(

                getUserId(jwt),

                returnId
        );
    }

    // ==========================================
    // AUTHENTICATION
    // ==========================================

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