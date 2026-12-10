package babyshop.service;

import java.math.BigDecimal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.returns.CreateReturnRequest;
import babyshop.dto.returns.ReturnItemRequest;
import babyshop.dto.returns.ReturnResponse;

import babyshop.entity.Order;
import babyshop.entity.OrderItem;
import babyshop.entity.ReturnItem;
import babyshop.entity.ReturnRequest;
import babyshop.entity.User;

import babyshop.enums.ReturnHistorySource;
import babyshop.enums.ReturnItemStatus;
import babyshop.enums.ReturnStatus;
import babyshop.enums.ReturnType;
import babyshop.enums.UserRole;

import babyshop.exception.ApiException;

import babyshop.repository.OrderRepository;
import babyshop.repository.OrderItemRepository;
import babyshop.repository.ReturnRequestRepository;
import babyshop.repository.ReturnItemRepository;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReturnRequestService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final UserRepository userRepository;

    private final OrderRepository orderRepository;

    private final OrderItemRepository orderItemRepository;

    private final ReturnPolicyService policyService;

    private final ReturnRequestRepository returnRepository;

    private final ReturnItemRepository returnItemRepository;

    private final ReturnNumberService numberService;

    private final ReturnIdempotencyService idempotencyService;

    private final ReturnQuantityService quantityService;

    private final ReturnPricingService pricingService;

    private final ReturnHistoryService historyService;

    private final ReturnQueryService queryService;

    // ==========================================
    // CREATE RETURN
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ReturnResponse createReturn(

            Long userId,
            String idempotencyKey,
            CreateReturnRequest request) {

        String key = idempotencyService.validateKey(
                idempotencyKey
        );

        validateRequest(request);

        String requestHash =
                idempotencyService.generateRequestHash(
                        request
                );

        User user = findActiveCustomer(userId);

        var existing = idempotencyService.findExistingReturn(

                userId,
                key,
                requestHash
        );

        if (existing.isPresent()) {

            return queryService.buildResponse(
                    existing.get()
            );
        }

        // Siparis kilidi: ayni siparis icin es zamanli
        // iade taleplerini siraya alir.

        Order order = orderRepository

                .findByIdAndUserIdForUpdate(
                        request.orderId(),
                        userId
                )

                .orElseThrow(() -> new ApiException(

                        HttpStatus.NOT_FOUND,
                        "ORDER_NOT_FOUND",
                        "Siparis bulunamadi"
                ));

        validateOrder(order);

        Map<Long, OrderItem> orderItems =
                loadOrderItems(order.getId());

        ReturnRequest returnRequest = createReturnEntity(

                user,
                order,
                key,
                requestHash,
                request
        );

        List<ReturnItem> returnItems = new ArrayList<>();

        BigDecimal totalRefundAmount = BigDecimal.ZERO;

        for (ReturnItemRequest itemRequest : request.items()) {

            OrderItem orderItem = orderItems.get(
                    itemRequest.orderItemId()
            );

            if (orderItem == null) {

                throw new ApiException(

                        HttpStatus.BAD_REQUEST,
                        "INVALID_ORDER_ITEM",
                        "Siparis kalemi bu siparise ait degil"
                );
            }

            quantityService.validateQuantity(

                    orderItem,
                    itemRequest.quantity()
            );

            long allocatedQuantity =

                    quantityService.getPendingQuantity(
                            orderItem.getId()
                    )

                    + quantityService.getApprovedQuantity(
                            orderItem.getId()
                    );

            ReturnItem returnItem = createReturnItem(

                    returnRequest,
                    orderItem,
                    itemRequest,
                    allocatedQuantity
            );

            returnItems.add(returnItem);

            totalRefundAmount = totalRefundAmount.add(
                    returnItem.getRequestedRefundAmount()
            );
        }

        if (totalRefundAmount.compareTo(
                order.getTotalPrice()) > 0) {

            throw new ApiException(

                    HttpStatus.CONFLICT,
                    "INVALID_RETURN_AMOUNT",
                    "Iade tutari siparis tutarini asamaz"
            );
        }

        returnRequest.setRequestedRefundAmount(
                totalRefundAmount
        );

        returnRepository.saveAndFlush(returnRequest);

        returnItemRepository.saveAll(returnItems);
        returnItemRepository.flush();

        historyService.record(

                returnRequest,
                null,
                ReturnStatus.REQUESTED,
                "Iade talebi olusturuldu",
                ReturnHistorySource.CUSTOMER,
                user
        );

        return queryService.buildResponse(returnRequest);
    }

    // ==========================================
    // VALIDATION
    // ==========================================

    private void validateRequest(
            CreateReturnRequest request) {

        if (request == null
                || request.orderId() == null
                || request.orderId() <= 0
                || request.returnType() == null
                || request.reason() == null
                || request.items() == null
                || request.items().isEmpty()
                || request.items().size() > 100) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,
                    "INVALID_RETURN_REQUEST",
                    "Gecersiz iade talebi"
            );
        }

        Set<Long> orderItemIds = new HashSet<>();

        for (ReturnItemRequest item : request.items()) {

            if (item == null
                    || item.orderItemId() == null
                    || item.orderItemId() <= 0
                    || item.quantity() == null
                    || item.quantity() <= 0
                    || item.reason() == null) {

                throw new ApiException(

                        HttpStatus.BAD_REQUEST,
                        "INVALID_RETURN_ITEM",
                        "Gecersiz iade kalemi"
                );
            }

            if (!orderItemIds.add(item.orderItemId())) {

                throw new ApiException(

                        HttpStatus.BAD_REQUEST,
                        "DUPLICATE_RETURN_ITEM",
                        "Ayni siparis kalemi birden fazla gonderilemez"
                );
            }
        }
    }

    // ==========================================
    // ORDER POLICY VALIDATION
    // ==========================================

    private void validateOrder(Order order) {

        policyService.validate(order);
    }

    // ==========================================
    // ENTITY CREATION
    // ==========================================

    private ReturnRequest createReturnEntity(

            User user,
            Order order,
            String key,
            String requestHash,
            CreateReturnRequest request) {

        ReturnRequest entity = new ReturnRequest();

        entity.setUser(user);
        entity.setOrder(order);

        entity.setReturnNumber(
                numberService.generateReturnNumber()
        );

        entity.setIdempotencyKey(key);
        entity.setRequestHash(requestHash);

        entity.setReturnType(request.returnType());
        entity.setStatus(ReturnStatus.REQUESTED);
        entity.setReason(request.reason());

        entity.setCustomerNote(

                idempotencyService.normalizeNote(
                        request.customerNote()
                )
        );

        entity.setCurrency(order.getCurrency());

        return entity;
    }

    private ReturnItem createReturnItem(

            ReturnRequest returnRequest,
            OrderItem orderItem,
            ReturnItemRequest request,
            long allocatedQuantity) {

        ReturnItem item = new ReturnItem();

        item.setReturnRequest(returnRequest);
        item.setOrderItem(orderItem);

        item.setQuantity(request.quantity());

        item.setStatus(ReturnItemStatus.REQUESTED);
        item.setReason(request.reason());

        item.setCustomerNote(

                idempotencyService.normalizeNote(
                        request.customerNote()
                )
        );

        if (returnRequest.getReturnType()
                == ReturnType.REFUND) {

            item.setUnitRefundAmount(

                    pricingService.calculateUnitRefundAmount(
                            orderItem
                    )
            );

            item.setRequestedRefundAmount(

                    pricingService.calculateRefundAmount(

                            orderItem,
                            request.quantity(),
                            allocatedQuantity
                    )
            );
        }

        return item;
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private Map<Long, OrderItem> loadOrderItems(Long orderId) {

        List<OrderItem> items = orderItemRepository
                .findByOrderIdOrderByIdAsc(orderId);

        Map<Long, OrderItem> result = new HashMap<>();

        for (OrderItem item : items) {

            result.put(item.getId(), item);
        }

        return result;
    }

    private User findActiveCustomer(Long userId) {

        User user = userRepository

                .findByIdForUpdate(userId)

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

        return user;
    }
}