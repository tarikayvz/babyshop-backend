package babyshop.mapper;

import java.time.Instant;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import babyshop.entity.Order;
import babyshop.entity.OrderItem;
import babyshop.entity.OrderAddress;
import babyshop.entity.OrderItemComponent;
import babyshop.entity.OrderStatusHistory;

import babyshop.enums.OrderStatus;
import babyshop.enums.PaymentStatus;
import babyshop.enums.OrderStockStatus;
import babyshop.enums.OrderAddressType;
import babyshop.enums.CartItemType;

import babyshop.dto.order.OrderResponse;
import babyshop.dto.order.OrderSummaryResponse;
import babyshop.dto.order.OrderItemResponse;
import babyshop.dto.order.OrderAddressResponse;
import babyshop.dto.order.OrderStatusHistoryResponse;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class OrderMapper {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final OrderItemMapper itemMapper;

    private final OrderAddressMapper addressMapper;

    // ==========================================
    // ORDER DETAIL RESPONSE
    // ==========================================

    public OrderResponse toResponse(

            Order order,

            List<OrderItem> items,

            List<OrderItemComponent> components,

            List<OrderAddress> addresses,

            List<OrderStatusHistory> histories) {

        // ======================================
        // GROUP COMPONENTS BY ORDER ITEM
        // ======================================

        Map<Long, List<OrderItemComponent>> componentMap =
                components.stream()

                    .collect(
                        Collectors.groupingBy(
                            component ->
                                component.getOrderItem().getId()
                        )
                    );

        // ======================================
        // ITEM RESPONSES
        // ======================================

        List<OrderItemResponse> itemResponses =
                items.stream()

                    .map(item -> itemMapper.toResponse(

                        item,

                        componentMap.getOrDefault(
                            item.getId(),
                            List.of()
                        )
                    ))

                    .toList();

        // ======================================
        // ADDRESSES
        // ======================================

        OrderAddressResponse shippingAddress =
                findAddress(
                    addresses,
                    OrderAddressType.SHIPPING
                );

        OrderAddressResponse billingAddress =
                findAddress(
                    addresses,
                    OrderAddressType.BILLING
                );

        // ======================================
        // STATUS HISTORY
        // ======================================

        List<OrderStatusHistoryResponse> statusHistory =
                histories.stream()

                    .map(this::toHistoryResponse)

                    .toList();

        // ======================================
        // QUANTITY CALCULATIONS
        // ======================================

        long totalQuantity = items.stream()

                .mapToLong(OrderItem::getQuantity)

                .sum();

        long normalProductQuantity = items.stream()

                .filter(item ->
                    item.getItemType() == CartItemType.PRODUCT
                )

                .mapToLong(OrderItem::getQuantity)

                .sum();

        long componentQuantity = components.stream()

                .mapToLong(
                    OrderItemComponent::getTotalQuantity
                )

                .sum();

        long totalProductQuantity =
                normalProductQuantity + componentQuantity;

        // ======================================
        // FINAL RESPONSE
        // ======================================

        return new OrderResponse(

            order.getId(),

            order.getOrderNumber(),

            order.getStatus(),

            order.getPaymentStatus(),

            order.getStockStatus(),

            order.getCurrency(),

            order.getSubtotal(),

            order.getDiscountAmount(),

            order.getPackagingFee(),

            order.getShippingFee(),

            order.getTotalPrice(),

            items.size(),

            totalQuantity,

            totalProductQuantity,

            order.getPreparationDays(),

            order.getCustomerNote(),

            order.getCustomerEmail(),

            order.getCancellationReason(),

            isPaymentAllowed(order),

            isCancellationAllowed(order),

            shippingAddress,

            billingAddress,

            itemResponses,

            statusHistory,

            order.getPaymentExpiresAt(),

            order.getPaidAt(),

            order.getCancelledAt(),

            order.getCreatedAt(),

            order.getUpdatedAt(),

            order.getPromotionDiscountAmount(),

            order.getPromotionName(),

            order.getPromotionCode()
        );
    }

    // ==========================================
    // SUMMARY RESPONSE
    // ==========================================

    public OrderSummaryResponse toSummaryResponse(

            Order order,

            List<OrderItem> items) {

        String primaryImageUrl = items.stream()

                .map(OrderItem::getImageUrl)

                .filter(url ->
                    url != null && !url.isBlank()
                )

                .findFirst()

                .orElse(null);

        return new OrderSummaryResponse(

            order.getId(),

            order.getOrderNumber(),

            order.getStatus(),

            order.getPaymentStatus(),

            order.getCurrency(),

            order.getTotalPrice(),

            items.size(),

            primaryImageUrl,

            order.getPaymentExpiresAt(),

            order.getCreatedAt()
        );
    }

    // ==========================================
    // STATUS HISTORY RESPONSE
    // ==========================================

    public OrderStatusHistoryResponse toHistoryResponse(
            OrderStatusHistory history) {

        return new OrderStatusHistoryResponse(

            history.getId(),

            history.getPreviousStatus(),

            history.getNewStatus(),

            history.getReason(),

            history.getCreatedAt()
        );
    }

    // ==========================================
    // FIND ADDRESS
    // ==========================================

    private OrderAddressResponse findAddress(

            List<OrderAddress> addresses,

            OrderAddressType addressType) {

        return addresses.stream()

                .filter(address ->
                    address.getAddressType() == addressType
                )

                .findFirst()

                .map(addressMapper::toResponse)

                .orElseThrow(() ->
                    new IllegalStateException(
                        "Siparis adresi bulunamadi: "
                            + addressType
                    )
                );
    }

    // ==========================================
    // PAYMENT AVAILABILITY
    // ==========================================

    private boolean isPaymentAllowed(Order order) {

        return order.getStatus()
                    == OrderStatus.PENDING_PAYMENT

                && order.getPaymentStatus()
                    == PaymentStatus.PENDING

                && order.getStockStatus()
                    == OrderStockStatus.RESERVED

                && order.getPaymentExpiresAt() != null

                && Instant.now().isBefore(
                    order.getPaymentExpiresAt()
                );
    }

    // ==========================================
    // CANCELLATION AVAILABILITY
    // ==========================================

    private boolean isCancellationAllowed(Order order) {

        return order.getStatus()
                    == OrderStatus.PENDING_PAYMENT

                && (

                    order.getPaymentStatus()
                        == PaymentStatus.PENDING

                    || order.getPaymentStatus()
                        == PaymentStatus.FAILED
                );
    }
}