package babyshop.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.Order;
import babyshop.entity.OrderItem;
import babyshop.entity.OrderItemComponent;
import babyshop.entity.OrderAddress;
import babyshop.entity.OrderStatusHistory;

import babyshop.dto.order.OrderResponse;

import babyshop.exception.ApiException;

import babyshop.mapper.OrderMapper;

import babyshop.repository.OrderRepository;
import babyshop.repository.OrderItemRepository;
import babyshop.repository.OrderItemComponentRepository;
import babyshop.repository.OrderAddressRepository;
import babyshop.repository.OrderStatusHistoryRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderQueryService {

    private final OrderRepository orderRepository;

    private final OrderItemRepository itemRepository;

    private final OrderItemComponentRepository componentRepository;

    private final OrderAddressRepository addressRepository;

    private final OrderStatusHistoryRepository historyRepository;

    private final OrderMapper orderMapper;

    // ==========================================
    // CUSTOMER ORDER DETAIL
    // ==========================================

    @Transactional(readOnly = true)
    public OrderResponse getCustomerOrder(

            Long userId,

            Long orderId) {

        Order order = orderRepository

                .findByIdAndUserId(

                    orderId,

                    userId
                )

                .orElseThrow(this::notFound);

        return buildResponse(order);
    }

    // ==========================================
    // ADMIN ORDER DETAIL
    // ==========================================

    @Transactional(readOnly = true)
    public OrderResponse getAdminOrder(Long orderId) {

        Order order = orderRepository

                .findById(orderId)

                .orElseThrow(this::notFound);

        return buildResponse(order);
    }

    // ==========================================
    // BUILD RESPONSE
    // ==========================================

    @Transactional(readOnly = true)
    public OrderResponse buildResponse(Order order) {

        Long orderId = order.getId();

        List<OrderItem> items =
                itemRepository
                    .findByOrderIdOrderByIdAsc(orderId);

        List<OrderItemComponent> components =
                componentRepository
                    .findByOrderItem_Order_IdOrderByIdAsc(
                        orderId
                    );

        List<OrderAddress> addresses =
                addressRepository
                    .findByOrderIdOrderByIdAsc(orderId);

        List<OrderStatusHistory> histories =
                historyRepository
                    .findByOrderIdOrderByCreatedAtAscIdAsc(
                        orderId
                    );

        return orderMapper.toResponse(

            order,

            items,

            components,

            addresses,

            histories
        );
    }

    private ApiException notFound() {

        return new ApiException(

            HttpStatus.NOT_FOUND,

            "ORDER_NOT_FOUND",

            "Siparis bulunamadi"
        );
    }
}