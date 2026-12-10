package babyshop.controller;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.returns.AdminReturnResponse;
import babyshop.dto.returns.InspectReturnRequest;
import babyshop.dto.returns.RestockReturnItemRequest;

import babyshop.exception.ApiException;

import babyshop.service.ReturnInspectionService;
import babyshop.service.ReturnStockService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/returns/{returnId}")
@RequiredArgsConstructor
public class AdminReturnInspectionController {

    private final ReturnInspectionService
            inspectionService;

    private final ReturnStockService stockService;

    // ==========================================
    // START INSPECTION
    // ==========================================

    @PatchMapping("/inspection/start")
    public AdminReturnResponse startInspection(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long returnId) {

        return inspectionService.startInspection(

                getAdminId(jwt),

                returnId
        );
    }

    // ==========================================
    // COMPLETE INSPECTION
    // ==========================================

    @PatchMapping("/inspection")
    public AdminReturnResponse inspectReturn(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long returnId,

            @Valid @RequestBody
            InspectReturnRequest request) {

        return inspectionService.inspectReturn(

                getAdminId(jwt),

                returnId,

                request
        );
    }

    // ==========================================
    // RESTOCK ITEM
    // ==========================================

    @PostMapping("/items/{returnItemId}/restock")
    public AdminReturnResponse restockItem(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long returnId,

            @PathVariable Long returnItemId,

            @Valid @RequestBody
            RestockReturnItemRequest request) {

        return stockService.restockItem(

                getAdminId(jwt),

                returnId,

                returnItemId,

                request
        );
    }

    // ==========================================
    // AUTHENTICATION
    // ==========================================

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