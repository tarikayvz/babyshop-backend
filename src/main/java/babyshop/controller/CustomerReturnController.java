package babyshop.controller;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.common.PageResponse;

import babyshop.dto.returns.CreateReturnRequest;
import babyshop.dto.returns.CancelReturnRequest;
import babyshop.dto.returns.ReturnResponse;
import babyshop.dto.returns.ReturnEligibilityResponse;
import babyshop.dto.returns.ReturnSummaryResponse;

import babyshop.enums.ReturnStatus;

import babyshop.exception.ApiException;

import babyshop.service.ReturnRequestService;
import babyshop.service.ReturnQueryService;
import babyshop.service.ReturnEligibilityService;
import babyshop.service.ReturnCancellationService;
import babyshop.service.ReturnListService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/returns")
@RequiredArgsConstructor
public class CustomerReturnController {

    private final ReturnRequestService returnService;

    private final ReturnQueryService queryService;

    private final ReturnEligibilityService eligibilityService;

    private final ReturnCancellationService cancellationService;

    private final ReturnListService listService;

    // ==========================================
    // CREATE RETURN
    // ==========================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReturnResponse createReturn(

            @AuthenticationPrincipal Jwt jwt,

            @RequestHeader("Idempotency-Key")
            String idempotencyKey,

            @Valid @RequestBody
            CreateReturnRequest request) {

        return returnService.createReturn(

                getUserId(jwt),

                idempotencyKey,

                request
        );
    }

    // ==========================================
    // LIST RETURNS
    // ==========================================

    @GetMapping
    public PageResponse<ReturnSummaryResponse> getReturns(

            @AuthenticationPrincipal Jwt jwt,

            @RequestParam(required = false)
            ReturnStatus status,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size) {

        return listService.getCustomerReturns(

                getUserId(jwt),

                status,

                page,

                size
        );
    }

    // ==========================================
    // RETURN DETAILS
    // ==========================================

    @GetMapping("/{returnId}")
    public ReturnResponse getReturn(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long returnId) {

        return queryService.getCustomerReturn(

                getUserId(jwt),

                returnId
        );
    }

    // ==========================================
    // RETURN ELIGIBILITY
    // ==========================================

    @GetMapping("/eligibility/{orderId}")
    public ReturnEligibilityResponse getEligibility(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long orderId) {

        return eligibilityService.getEligibility(

                getUserId(jwt),

                orderId
        );
    }

    // ==========================================
    // CANCEL RETURN
    // ==========================================

    @PatchMapping("/{returnId}/cancel")
    public ReturnResponse cancelReturn(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long returnId,

            @Valid @RequestBody
            CancelReturnRequest request) {

        return cancellationService.cancelCustomerReturn(

                getUserId(jwt),

                returnId,

                request.reason()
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

            Long userId = Long.valueOf(
                    jwt.getSubject()
            );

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