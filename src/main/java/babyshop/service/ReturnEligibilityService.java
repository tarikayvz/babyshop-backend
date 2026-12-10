package babyshop.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.returns.ReturnEligibilityResponse;
import babyshop.dto.returns.ReturnEligibleItemResponse;

import babyshop.entity.Order;
import babyshop.entity.OrderItem;
import babyshop.entity.User;

import babyshop.enums.UserRole;

import babyshop.exception.ApiException;

import babyshop.repository.OrderRepository;
import babyshop.repository.OrderItemRepository;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReturnEligibilityService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final OrderRepository orderRepository;

    private final OrderItemRepository orderItemRepository;

    private final UserRepository userRepository;

    private final ReturnPolicyService policyService;

    private final ReturnQuantityService quantityService;

    private final ReturnPricingService pricingService;

    // ==========================================
    // CUSTOMER ELIGIBILITY
    // ==========================================

    @Transactional(
            readOnly = true,
            isolation = Isolation.REPEATABLE_READ
    )
    public ReturnEligibilityResponse getEligibility(

            Long userId,
            Long orderId) {

        validateCustomer(userId);

        Order order = orderRepository

                .findByIdAndUserId(orderId, userId)

                .orElseThrow(() -> new ApiException(

                        HttpStatus.NOT_FOUND,
                        "ORDER_NOT_FOUND",
                        "Siparis bulunamadi"
                ));

        ReturnPolicyService.EligibilityResult policy =
                policyService.evaluate(order);

        List<OrderItem> orderItems = orderItemRepository
                .findByOrderIdOrderByIdAsc(orderId);

        List<ReturnEligibleItemResponse> items =
                new ArrayList<>();

        for (OrderItem orderItem : orderItems) {

            items.add(
                    buildItemResponse(orderItem, policy)
            );
        }

        boolean hasEligibleItem = items.stream()

                .anyMatch(
                        ReturnEligibleItemResponse::eligible
                );

        boolean eligible = policy.eligible()
                && hasEligibleItem;

        String ineligibilityReason = null;

        if (!policy.eligible()) {

            ineligibilityReason = policy.reason();

        } else if (!hasEligibleItem) {

            ineligibilityReason =
                    "Iade edilebilir siparis kalemi bulunamadi";
        }

        return new ReturnEligibilityResponse(

                order.getId(),
                order.getOrderNumber(),

                eligible,
                ineligibilityReason,

                policy.deliveredAt(),
                policy.returnDeadline(),

                items
        );
    }

    // ==========================================
    // ITEM ELIGIBILITY
    // ==========================================

    private ReturnEligibleItemResponse buildItemResponse(

            OrderItem orderItem,
            ReturnPolicyService.EligibilityResult policy) {

        long pendingQuantity =
                quantityService.getPendingQuantity(
                        orderItem.getId()
                );

        long approvedQuantity =
                quantityService.getApprovedQuantity(
                        orderItem.getId()
                );

        long allocatedQuantity =
                pendingQuantity + approvedQuantity;

        long availableQuantity = Math.max(

                0L,

                (long) orderItem.getQuantity()
                        - allocatedQuantity
        );

        boolean eligible = policy.eligible()
                && availableQuantity > 0;

        String reason = null;

        if (!policy.eligible()) {

            reason = policy.reason();

        } else if (availableQuantity == 0) {

            reason =
                    "Iade edilebilir urun miktari kalmadi";
        }

        BigDecimal unitRefundAmount =
                pricingService.calculateUnitRefundAmount(
                        orderItem
                );

        BigDecimal maximumRefundAmount =
                BigDecimal.ZERO;

        if (eligible) {

            maximumRefundAmount =
                    pricingService.calculateRefundAmount(

                            orderItem,

                            Math.toIntExact(
                                    availableQuantity
                            ),

                            allocatedQuantity
                    );
        }

        return new ReturnEligibleItemResponse(

                orderItem.getId(),

                orderItem.getName(),
                orderItem.getSku(),
                orderItem.getImageUrl(),

                orderItem.getQuantity(),

                pendingQuantity,
                approvedQuantity,

                eligible ? availableQuantity : 0L,

                unitRefundAmount,
                maximumRefundAmount,

                eligible,
                reason
        );
    }

    // ==========================================
    // CUSTOMER VALIDATION
    // ==========================================

    private void validateCustomer(Long userId) {

        User user = userRepository

                .findById(userId)

                .orElseThrow(() -> new ApiException(

                        HttpStatus.UNAUTHORIZED,
                        "USER_NOT_FOUND",
                        "Kullanici bulunamadi"
                ));

        if (!user.isActive()
                || user.getRole() != UserRole.CUSTOMER) {

            throw new ApiException(

                    HttpStatus.FORBIDDEN,
                    "CUSTOMER_ACCESS_DENIED",
                    "Musteri erisimi reddedildi"
            );
        }
    }
}