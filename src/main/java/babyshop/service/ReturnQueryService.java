package babyshop.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.returns.ReturnResponse;
import babyshop.dto.returns.AdminReturnResponse;

import babyshop.entity.ReturnRequest;
import babyshop.entity.ReturnItem;
import babyshop.entity.ReturnShipment;
import babyshop.entity.ReturnHistory;
import babyshop.entity.User;

import babyshop.enums.UserRole;

import babyshop.exception.ApiException;

import babyshop.mapper.ReturnMapper;

import babyshop.repository.ReturnRequestRepository;
import babyshop.repository.ReturnItemRepository;
import babyshop.repository.ReturnShipmentRepository;
import babyshop.repository.ReturnHistoryRepository;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReturnQueryService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final ReturnRequestRepository returnRepository;

    private final ReturnItemRepository itemRepository;

    private final ReturnShipmentRepository shipmentRepository;

    private final ReturnHistoryRepository historyRepository;

    private final ReturnMapper returnMapper;

    private final UserRepository userRepository;

    // ==========================================
    // CUSTOMER RETURN DETAILS
    // ==========================================

    @Transactional(readOnly = true)
    public ReturnResponse getCustomerReturn(

            Long userId,
            Long returnId) {

        validateActiveUser(
                userId,
                UserRole.CUSTOMER
        );

        ReturnRequest request = returnRepository

                .findByIdAndUserId(returnId, userId)

                .orElseThrow(this::notFound);

        return buildResponse(request);
    }

    // ==========================================
    // AUTHORIZED ADMIN RETURN DETAILS
    // ==========================================

    @Transactional(readOnly = true)
    public AdminReturnResponse getAuthorizedAdminReturn(

            Long adminId,
            Long returnId) {

        validateActiveUser(
                adminId,
                UserRole.ADMIN
        );

        return getAdminReturn(returnId);
    }

    // ==========================================
    // INTERNAL ADMIN RETURN DETAILS
    // ==========================================

    @Transactional(readOnly = true)
    public AdminReturnResponse getAdminReturn(
            Long returnId) {

        ReturnRequest request = returnRepository

                .findById(returnId)

                .orElseThrow(this::notFound);

        List<ReturnItem> items = itemRepository

                .findByReturnRequestIdOrderByIdAsc(
                        returnId
                );

        ReturnShipment shipment = shipmentRepository

                .findByReturnRequestId(returnId)

                .orElse(null);

        List<ReturnHistory> histories = historyRepository

                .findByReturnRequestIdOrderByCreatedAtAscIdAsc(
                        returnId
                );

        return returnMapper.toAdminResponse(

                request,
                items,
                shipment,
                histories
        );
    }

    // ==========================================
    // BUILD CUSTOMER RESPONSE
    // ==========================================

    @Transactional(readOnly = true)
    public ReturnResponse buildResponse(
            ReturnRequest request) {

        Long returnId = request.getId();

        List<ReturnItem> items = itemRepository

                .findByReturnRequestIdOrderByIdAsc(
                        returnId
                );

        ReturnShipment shipment = shipmentRepository

                .findByReturnRequestId(returnId)

                .orElse(null);

        List<ReturnHistory> histories = historyRepository

                .findByReturnRequestIdOrderByCreatedAtAscIdAsc(
                        returnId
                );

        return returnMapper.toResponse(

                request,
                items,
                shipment,
                histories
        );
    }

    // ==========================================
    // USER VALIDATION
    // ==========================================

    private void validateActiveUser(

            Long userId,
            UserRole role) {

        User user = userRepository

                .findById(userId)

                .orElseThrow(() -> new ApiException(

                        HttpStatus.UNAUTHORIZED,

                        "USER_NOT_FOUND",

                        "Kullanici bulunamadi"
                ));

        if (!user.isActive()
                || user.getRole() != role) {

            throw new ApiException(

                    HttpStatus.FORBIDDEN,

                    "RETURN_ACCESS_DENIED",

                    "Iade erisimi reddedildi"
            );
        }
    }

    // ==========================================
    // EXCEPTION HELPERS
    // ==========================================

    private ApiException notFound() {

        return new ApiException(

                HttpStatus.NOT_FOUND,

                "RETURN_NOT_FOUND",

                "Iade talebi bulunamadi"
        );
    }
}