package babyshop.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import java.util.EnumMap;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.order.AdminOrderFilterRequest;
import babyshop.dto.order.AdminOrderSummaryResponse;
import babyshop.dto.order.AdminOrderStatisticsResponse;
import babyshop.dto.order.OrderResponse;

import babyshop.entity.Order;
import babyshop.entity.User;

import babyshop.enums.OrderStatus;
import babyshop.enums.PaymentStatus;
import babyshop.enums.UserRole;

import babyshop.exception.ApiException;

import babyshop.mapper.AdminOrderMapper;

import babyshop.repository.OrderRepository;
import babyshop.repository.UserRepository;

import babyshop.specification.AdminOrderSpecification;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminOrderService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final OrderRepository orderRepository;

    private final UserRepository userRepository;

    private final AdminOrderMapper adminOrderMapper;

    private final OrderQueryService queryService;

    // ==========================================
    // GET ALL ORDERS
    // ==========================================

    @Transactional(readOnly = true)
    public Page<AdminOrderSummaryResponse> getOrders(

            Long adminId,

            AdminOrderFilterRequest request) {

        validateAdmin(adminId);

        validateFilter(request);

        Pageable pageable = PageRequest.of(

            request.page(),

            request.size(),

            Sort.by(

                Sort.Order.desc("createdAt"),

                Sort.Order.desc("id")
            )
        );

        return orderRepository

                .findAll(

                    AdminOrderSpecification.filter(
                        request
                    ),

                    pageable
                )

                .map(
                    adminOrderMapper::toSummaryResponse
                );
    }

    // ==========================================
    // GET ORDER DETAIL
    // ==========================================

    @Transactional(readOnly = true)
    public OrderResponse getOrder(

            Long adminId,

            Long orderId) {

        validateAdmin(adminId);

        return queryService.getAdminOrder(orderId);
    }

    // ==========================================
    // GET ORDER BY NUMBER
    // ==========================================

    @Transactional(readOnly = true)
    public OrderResponse getOrderByNumber(

            Long adminId,

            String orderNumber) {

        validateAdmin(adminId);

        if (orderNumber == null

                || orderNumber.isBlank()

                || orderNumber.length() > 50) {

            throw badRequest(

                "INVALID_ORDER_NUMBER",

                "Gecersiz siparis numarasi"
            );
        }

        Order order = orderRepository

                .findByOrderNumber(
                    orderNumber.trim()
                )

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "ORDER_NOT_FOUND",

                    "Siparis bulunamadi"
                ));

        return queryService.buildResponse(order);
    }

    // ==========================================
    // ORDER STATISTICS
    // ==========================================

    @Transactional(
        readOnly = true,
        isolation = Isolation.REPEATABLE_READ
    )
    public AdminOrderStatisticsResponse getStatistics(
            Long adminId) {

        validateAdmin(adminId);

        // ======================================
        // GROUPED STATUS COUNTS
        // ======================================

        Map<OrderStatus, Long> counts =
                new EnumMap<>(OrderStatus.class);

        for (Object[] row :
                orderRepository.countGroupedByStatus()) {

            OrderStatus status =
                    (OrderStatus) row[0];

            long count =
                    ((Number) row[1]).longValue();

            counts.put(status, count);
        }

        long totalOrders = counts.values()

                .stream()

                .mapToLong(Long::longValue)

                .sum();

        // ======================================
        // TODAY DATE RANGE
        // ======================================

        LocalDate today = LocalDate.now(ZONE_ID);

        Instant start = today

                .atStartOfDay(ZONE_ID)

                .toInstant();

        Instant end = today

                .plusDays(1)

                .atStartOfDay(ZONE_ID)

                .toInstant();

        // ======================================
        // TODAY ORDERS
        // ======================================

        long todayOrders = orderRepository

                .countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(

                    start,

                    end
                );

        // ======================================
        // PAID ORDERS
        // ======================================

        long paidOrders =
                orderRepository.countByPaymentStatus(
                    PaymentStatus.PAID
                );

        // ======================================
        // PAID AMOUNTS
        // ======================================

        BigDecimal totalPaidAmount =
                orderRepository.sumTotalByPaymentStatus(
                    PaymentStatus.PAID
                );

        BigDecimal todayPaidAmount =
                orderRepository.sumPaidAmountBetween(

                    PaymentStatus.PAID,

                    start,

                    end
                );

        // ======================================
        // BUILD RESPONSE
        // ======================================

        return new AdminOrderStatisticsResponse(

            totalOrders,

            getCount(
                counts,
                OrderStatus.PENDING_PAYMENT
            ),

            getCount(
                counts,
                OrderStatus.CONFIRMED
            ),

            getCount(
                counts,
                OrderStatus.PREPARING
            ),

            getCount(
                counts,
                OrderStatus.READY_TO_SHIP
            ),

            getCount(
                counts,
                OrderStatus.SHIPPED
            ),

            getCount(
                counts,
                OrderStatus.DELIVERED
            ),

            getCount(
                counts,
                OrderStatus.CANCELLED
            ),

            getCount(
                counts,
                OrderStatus.EXPIRED
            ),

            paidOrders,

            todayOrders,

            normalizeMoney(totalPaidAmount),

            normalizeMoney(todayPaidAmount),

            "TRY"
        );
    }

    // ==========================================
    // GET STATUS COUNT
    // ==========================================

    private long getCount(

            Map<OrderStatus, Long> counts,

            OrderStatus status) {

        return counts.getOrDefault(
            status,
            0L
        );
    }

    // ==========================================
    // VALIDATE FILTER
    // ==========================================

    private void validateFilter(
            AdminOrderFilterRequest request) {

        if (request.page() < 0

                || request.size() < 1

                || request.size() > 100) {

            throw badRequest(

                "INVALID_PAGINATION",

                "Gecersiz sayfalama bilgisi"
            );
        }

        if (request.startDate() != null

                && request.endDate() != null

                && request.startDate()
                    .isAfter(request.endDate())) {

            throw badRequest(

                "INVALID_DATE_RANGE",

                "Baslangic tarihi bitis tarihinden buyuk olamaz"
            );
        }

        if (request.minTotal() != null

                && request.maxTotal() != null

                && request.minTotal()
                    .compareTo(request.maxTotal()) > 0) {

            throw badRequest(

                "INVALID_PRICE_RANGE",

                "Minimum tutar maksimum tutardan buyuk olamaz"
            );
        }
    }

    // ==========================================
    // VALIDATE ADMIN
    // ==========================================

    private void validateAdmin(Long adminId) {

        User admin = userRepository

                .findById(adminId)

                .orElseThrow(() -> new ApiException(

                    HttpStatus.UNAUTHORIZED,

                    "USER_NOT_FOUND",

                    "Kullanici bulunamadi"
                ));

        if (!admin.isActive()

                || admin.getRole() != UserRole.ADMIN) {

            throw new ApiException(

                HttpStatus.FORBIDDEN,

                "ACCESS_DENIED",

                "Bu islem icin admin yetkisi gereklidir"
            );
        }
    }

    // ==========================================
    // NORMALIZE MONEY
    // ==========================================

    private BigDecimal normalizeMoney(
            BigDecimal amount) {

        return (amount == null

                ? BigDecimal.ZERO

                : amount)

                .setScale(
                    2,
                    RoundingMode.HALF_UP
                );
    }

    // ==========================================
    // EXCEPTIONS
    // ==========================================

    private ApiException badRequest(

            String code,

            String message) {

        return new ApiException(

            HttpStatus.BAD_REQUEST,

            code,

            message
        );
    }
}