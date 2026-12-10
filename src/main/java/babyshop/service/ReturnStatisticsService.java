package babyshop.service;

import java.math.BigDecimal;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.returns.ReturnStatisticsResponse;

import babyshop.entity.User;

import babyshop.enums.ReturnStatus;
import babyshop.enums.ReturnType;
import babyshop.enums.UserRole;

import babyshop.exception.ApiException;

import babyshop.repository.ReturnRequestRepository;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReturnStatisticsService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final Set<ReturnStatus>
            TERMINAL_STATUSES = Set.of(

                    ReturnStatus.COMPLETED,

                    ReturnStatus.REJECTED,

                    ReturnStatus.CANCELLED
            );

    private static final Set<ReturnStatus>
            EXCLUDED_REFUND_STATUSES = Set.of(

                    ReturnStatus.REJECTED,

                    ReturnStatus.CANCELLED
            );

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final ReturnRequestRepository
            returnRepository;

    private final UserRepository userRepository;

    // ==========================================
    // RETURN STATISTICS
    // ==========================================

    @Transactional(
            readOnly = true,
            isolation = Isolation.REPEATABLE_READ
    )
    public ReturnStatisticsResponse getStatistics(
            Long adminId) {

        validateAdmin(adminId);

        Map<ReturnStatus, Long> statusDistribution =
                getStatusDistribution();

        Map<ReturnType, Long> typeDistribution =
                getTypeDistribution();

        long totalReturns = statusDistribution

                .values()

                .stream()

                .mapToLong(Long::longValue)

                .sum();

        long activeReturns = statusDistribution

                .entrySet()

                .stream()

                .filter(entry ->
                        !TERMINAL_STATUSES.contains(
                                entry.getKey()
                        )
                )

                .mapToLong(Map.Entry::getValue)

                .sum();

        long awaitingShipment =

                statusDistribution.get(
                        ReturnStatus.APPROVED
                )

                + statusDistribution.get(
                        ReturnStatus.AWAITING_SHIPMENT
                );

        long awaitingInspection =

                statusDistribution.get(
                        ReturnStatus.RECEIVED
                )

                + statusDistribution.get(
                        ReturnStatus.INSPECTING
                );

        BigDecimal requestedAmount = safeAmount(

                returnRepository
                        .sumRequestedRefundAmount()
        );

        BigDecimal approvedAmount = safeAmount(

                returnRepository.sumApprovedRefundAmount(

                        EXCLUDED_REFUND_STATUSES
                )
        );

        BigDecimal refundedAmount = safeAmount(

                returnRepository.sumRefundedAmount()
        );

        BigDecimal pendingRefundAmount = safeAmount(

                returnRepository.sumPendingRefundAmount(

                        Set.of(

                                ReturnStatus.REFUND_PENDING,

                                ReturnStatus.REQUIRES_REVIEW
                        )
                )
        );

        return new ReturnStatisticsResponse(

                totalReturns,

                activeReturns,

                statusDistribution.get(
                        ReturnStatus.REQUESTED
                ),

                awaitingShipment,

                awaitingInspection,

                statusDistribution.get(
                        ReturnStatus.REFUND_PENDING
                ),

                statusDistribution.get(
                        ReturnStatus.EXCHANGE_PENDING
                ),

                statusDistribution.get(
                        ReturnStatus.REQUIRES_REVIEW
                ),

                statusDistribution.get(
                        ReturnStatus.COMPLETED
                ),

                statusDistribution.get(
                        ReturnStatus.REJECTED
                ),

                statusDistribution.get(
                        ReturnStatus.CANCELLED
                ),

                requestedAmount,

                approvedAmount,

                refundedAmount,

                pendingRefundAmount,

                statusDistribution,

                typeDistribution
        );
    }

    // ==========================================
    // STATUS DISTRIBUTION
    // ==========================================

    private Map<ReturnStatus, Long>
            getStatusDistribution() {

        Map<ReturnStatus, Long> result =
                new EnumMap<>(ReturnStatus.class);

        for (ReturnStatus status
                : ReturnStatus.values()) {

            result.put(status, 0L);
        }

        for (Object[] row
                : returnRepository.countGroupedByStatus()) {

            ReturnStatus status =
                    (ReturnStatus) row[0];

            long count =
                    ((Number) row[1]).longValue();

            result.put(status, count);
        }

        return result;
    }

    // ==========================================
    // TYPE DISTRIBUTION
    // ==========================================

    private Map<ReturnType, Long>
            getTypeDistribution() {

        Map<ReturnType, Long> result =
                new EnumMap<>(ReturnType.class);

        for (ReturnType type : ReturnType.values()) {

            result.put(type, 0L);
        }

        for (Object[] row
                : returnRepository.countGroupedByType()) {

            ReturnType type =
                    (ReturnType) row[0];

            long count =
                    ((Number) row[1]).longValue();

            result.put(type, count);
        }

        return result;
    }

    // ==========================================
    // AUTHORIZATION
    // ==========================================

    private void validateAdmin(Long adminId) {

        User user = userRepository

                .findById(adminId)

                .orElseThrow(() -> new ApiException(

                        HttpStatus.UNAUTHORIZED,

                        "USER_NOT_FOUND",

                        "Kullanici bulunamadi"
                ));

        if (!user.isActive()

                || user.getRole() != UserRole.ADMIN) {

            throw new ApiException(

                    HttpStatus.FORBIDDEN,

                    "RETURN_STATISTICS_ACCESS_DENIED",

                    "Iade istatistiklerine erisim reddedildi"
            );
        }
    }

    private BigDecimal safeAmount(BigDecimal amount) {

        return amount == null

                ? BigDecimal.ZERO

                : amount;
    }
}