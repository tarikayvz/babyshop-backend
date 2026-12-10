package babyshop.controller;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.common.PageResponse;

import babyshop.dto.returns.AdminReturnResponse;
import babyshop.dto.returns.ApproveReturnRequest;
import babyshop.dto.returns.RejectReturnRequest;
import babyshop.dto.returns.ReturnSummaryResponse;

import babyshop.enums.ReturnStatus;
import babyshop.enums.ReturnType;

import babyshop.exception.ApiException;

import babyshop.service.ReturnReviewService;
import babyshop.service.ReturnQueryService;
import babyshop.service.ReturnListService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/returns")
@RequiredArgsConstructor
public class AdminReturnController {

    private final ReturnReviewService reviewService;

    private final ReturnQueryService queryService;

    private final ReturnListService listService;

    // ==========================================
    // LIST RETURNS
    // ==========================================

    @GetMapping
    public PageResponse<ReturnSummaryResponse> getReturns(

            @AuthenticationPrincipal Jwt jwt,

            @RequestParam(required = false)
            ReturnStatus status,

            @RequestParam(required = false)
            ReturnType returnType,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size) {

        return listService.getAdminReturns(

                getAdminId(jwt),

                status,

                returnType,

                page,

                size
        );
    }

    // ==========================================
    // RETURN DETAILS
    // ==========================================

    @GetMapping("/{returnId}")
    public AdminReturnResponse getReturn(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long returnId) {

        return queryService.getAuthorizedAdminReturn(

                getAdminId(jwt),

                returnId
        );
    }

    // ==========================================
    // APPROVE
    // ==========================================

    @PatchMapping("/{returnId}/approve")
    public AdminReturnResponse approveReturn(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long returnId,

            @Valid @RequestBody
            ApproveReturnRequest request) {

        return reviewService.approveReturn(

                getAdminId(jwt),

                returnId,

                request
        );
    }

    // ==========================================
    // REJECT
    // ==========================================

    @PatchMapping("/{returnId}/reject")
    public AdminReturnResponse rejectReturn(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long returnId,

            @Valid @RequestBody
            RejectReturnRequest request) {

        return reviewService.rejectReturn(

                getAdminId(jwt),

                returnId,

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

            Long adminId = Long.valueOf(
                    jwt.getSubject()
            );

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