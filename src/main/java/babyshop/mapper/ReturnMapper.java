package babyshop.mapper;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Component;

import babyshop.dto.returns.AdminReturnResponse;
import babyshop.dto.returns.ReturnResponse;
import babyshop.dto.returns.ReturnSummaryResponse;

import babyshop.entity.ReturnHistory;
import babyshop.entity.ReturnItem;
import babyshop.entity.ReturnRequest;
import babyshop.entity.ReturnShipment;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ReturnMapper {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final ReturnItemMapper itemMapper;

    private final ReturnShipmentMapper shipmentMapper;

    private final ReturnHistoryMapper historyMapper;

    // ==========================================
    // CUSTOMER RESPONSE
    // ==========================================

    public ReturnResponse toResponse(

            ReturnRequest request,
            List<ReturnItem> items,
            ReturnShipment shipment,
            List<ReturnHistory> histories) {

        long totalQuantity = items.stream()
                .mapToLong(ReturnItem::getQuantity)
                .sum();

        long totalApprovedQuantity = items.stream()
                .mapToLong(ReturnItem::getApprovedQuantity)
                .sum();

        long totalReceivedQuantity = items.stream()
                .mapToLong(ReturnItem::getReceivedQuantity)
                .sum();

        long totalRestockedQuantity = items.stream()
                .mapToLong(ReturnItem::getRestockedQuantity)
                .sum();

        return new ReturnResponse(

                request.getId(),
                request.getReturnNumber(),

                request.getOrder().getId(),
                request.getOrder().getOrderNumber(),

                request.getReturnType(),
                request.getStatus(),
                request.getReason(),

                request.getCustomerNote(),
                request.getRejectionReason(),
                request.getCancellationReason(),

                request.getRequestedRefundAmount(),
                request.getApprovedRefundAmount(),
                request.getRefundedAmount(),
                request.getRemainingRefundAmount(),

                request.getCurrency(),

                items.size(),
                totalQuantity,
                totalApprovedQuantity,
                totalReceivedQuantity,
                totalRestockedQuantity,

                request.isCancellable(),
                request.isTerminal(),
                request.isFullyRefunded(),

                items.stream()
                        .map(itemMapper::toResponse)
                        .toList(),

                shipmentMapper.toResponse(shipment),

                histories.stream()
                        .map(historyMapper::toResponse)
                        .toList(),

                request.getReviewedAt(),
                request.getApprovedAt(),
                request.getRejectedAt(),
                request.getReceivedAt(),
                request.getCompletedAt(),
                request.getCancelledAt(),

                request.getCreatedAt(),
                request.getUpdatedAt()
        );
    }

    // ==========================================
    // ADMIN RESPONSE
    // ==========================================

    public AdminReturnResponse toAdminResponse(

            ReturnRequest request,
            List<ReturnItem> items,
            ReturnShipment shipment,
            List<ReturnHistory> histories) {

        Long reviewedById =
                request.getReviewedBy() != null
                    ? request.getReviewedBy().getId()
                    : null;

        return new AdminReturnResponse(

                toResponse(
                        request,
                        items,
                        shipment,
                        histories
                ),

                request.getUser().getId(),

                request.getOrder().getCustomerEmail(),

                request.getAdminNote(),

                reviewedById,

                request.isReviewable(),

                items.stream()
                        .map(itemMapper::toAdminResponse)
                        .toList()
        );
    }

    // ==========================================
    // SUMMARY RESPONSE
    // ==========================================

    public ReturnSummaryResponse toSummaryResponse(

            ReturnRequest request,
            List<ReturnItem> items) {

        long totalQuantity = items.stream()
                .mapToLong(ReturnItem::getQuantity)
                .sum();

        String primaryImageUrl = items.stream()

                .map(ReturnItem::getOrderItem)

                .map(orderItem -> orderItem.getImageUrl())

                .filter(Objects::nonNull)

                .filter(url -> !url.isBlank())

                .findFirst()

                .orElse(null);

        return new ReturnSummaryResponse(

                request.getId(),
                request.getReturnNumber(),

                request.getOrder().getId(),
                request.getOrder().getOrderNumber(),

                request.getReturnType(),
                request.getStatus(),
                request.getReason(),

                items.size(),
                totalQuantity,

                primaryImageUrl,

                request.getRequestedRefundAmount(),
                request.getApprovedRefundAmount(),
                request.getRefundedAmount(),

                request.getCurrency(),

                request.isCancellable(),

                request.getCreatedAt(),
                request.getUpdatedAt()
        );
    }
}