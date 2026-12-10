package babyshop.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.returns.ReturnHistoryResponse;
import babyshop.dto.returns.AdminReturnHistoryResponse;

import babyshop.entity.ReturnHistory;
import babyshop.entity.User;

import babyshop.enums.UserRole;

import babyshop.exception.ApiException;

import babyshop.mapper.ReturnHistoryMapper;

import babyshop.repository.ReturnHistoryRepository;
import babyshop.repository.ReturnRequestRepository;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReturnHistoryQueryService {

    private final ReturnHistoryRepository
            historyRepository;

    private final ReturnRequestRepository
            returnRepository;

    private final UserRepository userRepository;

    private final ReturnHistoryMapper historyMapper;

    // ==========================================
    // CUSTOMER HISTORY
    // ==========================================

    @Transactional(readOnly = true)
    public List<ReturnHistoryResponse> getCustomerHistory(

            Long userId,

            Long returnId) {

        validateUser(

                userId,

                UserRole.CUSTOMER
        );

        returnRepository

                .findByIdAndUserId(returnId, userId)

                .orElseThrow(this::notFound);

        return historyRepository

                .findByReturnRequestIdOrderByCreatedAtAscIdAsc(

                        returnId
                )

                .stream()

                .map(historyMapper::toResponse)

                .toList();
    }

    // ==========================================
    // ADMIN HISTORY
    // ==========================================

    @Transactional(readOnly = true)
    public List<AdminReturnHistoryResponse> getAdminHistory(

            Long adminId,

            Long returnId) {

        validateUser(

                adminId,

                UserRole.ADMIN
        );

        returnRepository

                .findById(returnId)

                .orElseThrow(this::notFound);

        return historyRepository

                .findByReturnRequestIdOrderByCreatedAtAscIdAsc(

                        returnId
                )

                .stream()

                .map(this::toAdminResponse)

                .toList();
    }

    // ==========================================
    // ADMIN MAPPING
    // ==========================================

    private AdminReturnHistoryResponse toAdminResponse(
            ReturnHistory history) {

        return new AdminReturnHistoryResponse(

                history.getId(),

                history.getReturnRequest().getId(),

                history.getPreviousStatus(),

                history.getNewStatus(),

                history.getDescription(),

                history.getSource(),

                history.getChangedBy() == null

                        ? null

                        : history.getChangedBy().getId(),

                history.getCreatedAt()
        );
    }

    // ==========================================
    // AUTHORIZATION
    // ==========================================

    private void validateUser(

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

                    "RETURN_HISTORY_ACCESS_DENIED",

                    "Iade gecmisine erisim reddedildi"
            );
        }
    }

    private ApiException notFound() {

        return new ApiException(

                HttpStatus.NOT_FOUND,

                "RETURN_NOT_FOUND",

                "Iade talebi bulunamadi"
        );
    }
}