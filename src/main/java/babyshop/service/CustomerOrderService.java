package babyshop.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.order.OrderResponse;
import babyshop.dto.order.OrderSummaryResponse;

import babyshop.entity.Order;
import babyshop.entity.OrderItem;
import babyshop.entity.User;

import babyshop.enums.OrderStatus;
import babyshop.enums.UserRole;

import babyshop.exception.ApiException;

import babyshop.mapper.OrderMapper;

import babyshop.repository.OrderRepository;
import babyshop.repository.OrderItemRepository;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CustomerOrderService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final OrderRepository orderRepository;

    private final OrderItemRepository itemRepository;

    private final UserRepository userRepository;

    private final OrderMapper orderMapper;

    private final OrderQueryService queryService;

    // ==========================================
    // GET CUSTOMER ORDERS
    // ==========================================

    @Transactional(readOnly = true)
    public Page<OrderSummaryResponse> getOrders(

            Long userId,

            OrderStatus status,

            int page,

            int size) {

        validateCustomer(userId);

        validatePagination(page, size);

        Pageable pageable = PageRequest.of(

            page,

            size,

            Sort.by(

                Sort.Order.desc("createdAt"),

                Sort.Order.desc("id")
            )
        );

        Page<Order> orders;

        if (status == null) {

            orders = orderRepository.findByUserId(

                userId,

                pageable
            );

        } else {

            orders = orderRepository.findByUserIdAndStatus(

                userId,

                status,

                pageable
            );
        }

        return orders.map(order -> {

            List<OrderItem> items =
                    itemRepository
                        .findByOrderIdOrderByIdAsc(
                            order.getId()
                        );

            return orderMapper.toSummaryResponse(

                order,

                items
            );
        });
    }

    // ==========================================
    // GET ORDER BY ID
    // ==========================================

    @Transactional(readOnly = true)
    public OrderResponse getOrder(

            Long userId,

            Long orderId) {

        validateCustomer(userId);

        return queryService.getCustomerOrder(

            userId,

            orderId
        );
    }

    // ==========================================
    // GET ORDER BY NUMBER
    // ==========================================

    @Transactional(readOnly = true)
    public OrderResponse getOrderByNumber(

            Long userId,

            String orderNumber) {

        validateCustomer(userId);

        if (orderNumber == null

                || orderNumber.isBlank()

                || orderNumber.length() > 50) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_ORDER_NUMBER",

                "Gecersiz siparis numarasi"
            );
        }

        Order order = orderRepository

                .findByOrderNumberAndUserId(

                    orderNumber.trim(),

                    userId
                )

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "ORDER_NOT_FOUND",

                    "Siparis bulunamadi"
                ));

        return queryService.buildResponse(order);
    }

    // ==========================================
    // VALIDATE CUSTOMER
    // ==========================================

    private void validateCustomer(Long userId) {

        User user = userRepository.findById(userId)

                .orElseThrow(() -> new ApiException(

                    HttpStatus.UNAUTHORIZED,

                    "USER_NOT_FOUND",

                    "Kullanici bulunamadi"
                ));

        if (!user.isActive()) {

            throw new ApiException(

                HttpStatus.FORBIDDEN,

                "ACCOUNT_DISABLED",

                "Kullanici hesabi aktif degil"
            );
        }

        if (user.getRole() != UserRole.CUSTOMER) {

            throw new ApiException(

                HttpStatus.FORBIDDEN,

                "ACCESS_DENIED",

                "Bu islem icin yetkiniz bulunmuyor"
            );
        }
    }

    // ==========================================
    // VALIDATE PAGINATION
    // ==========================================

    private void validatePagination(

            int page,

            int size) {

        if (page < 0 || size < 1 || size > 100) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_PAGINATION",

                "Sayfa numarasi veya boyutu gecersiz"
            );
        }
    }
}