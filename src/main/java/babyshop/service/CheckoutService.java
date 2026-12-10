package babyshop.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.Cart;
import babyshop.entity.Order;
import babyshop.entity.UserAddress;
import babyshop.entity.OrderStatusHistory;

import babyshop.enums.OrderStatus;
import babyshop.enums.PaymentStatus;
import babyshop.enums.OrderStockStatus;

import babyshop.dto.cart.CartResponse;
import babyshop.dto.order.CreateOrderRequest;
import babyshop.dto.order.OrderResponse;
import babyshop.dto.shipping.ShippingQuoteResponse;

import babyshop.exception.ApiException;

import babyshop.repository.OrderRepository;
import babyshop.repository.UserAddressRepository;
import babyshop.repository.OrderStatusHistoryRepository;

import babyshop.service.CheckoutShippingService.ShippingSelection;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CheckoutService {

    private final NotificationEventService notificationEventService;

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final BigDecimal MAXIMUM_AMOUNT =
            new BigDecimal("999999999999.99");

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final CartAccessService cartAccessService;

    private final CartPricingService cartPricingService;

    private final CartService cartService;

    private final CheckoutLockService checkoutLockService;

    private final OrderNumberService orderNumberService;

    private final OrderIdempotencyService idempotencyService;

    private final OrderSnapshotService snapshotService;

    private final OrderStockService orderStockService;

    private final OrderQueryService orderQueryService;

    private final OrderRepository orderRepository;

    private final UserAddressRepository addressRepository;

    private final OrderStatusHistoryRepository historyRepository;

    private final CheckoutShippingService checkoutShippingService;

    private final ShipmentCreationService shipmentCreationService;
    
    private final PromotionUsageService promotionUsageService;

    // ==========================================
    // CONFIGURATION
    // ==========================================

    @Value("${app.checkout.payment-expiration-minutes:15}")
    private long paymentExpirationMinutes;

    // ==========================================
    // CREATE ORDER
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderResponse createOrder(

            Long userId,

            String idempotencyKey,

            CreateOrderRequest request
    ) {

        // ======================================
        // VALIDATE IDEMPOTENCY KEY
        // ======================================

        String key = idempotencyService.validateKey(
                idempotencyKey
        );

        String requestHash =
                idempotencyService.generateRequestHash(
                    request
                );

        // ======================================
        // LOCK CUSTOMER AND CART
        // ======================================

        Cart cart =
                cartAccessService.getOrCreateLockedCart(
                    userId
                );

        // ======================================
        // CHECK EXISTING ORDER
        // ======================================

        Optional<Order> existingOrder =
                idempotencyService.findExistingOrder(

                    userId,

                    key,

                    requestHash
                );

        if (existingOrder.isPresent()) {

            return orderQueryService.buildResponse(
                    existingOrder.get()
            );
        }

        // ======================================
        // VALIDATE CONFIGURATION
        // ======================================

        validateConfiguration();

        // ======================================
        // VALIDATE ADDRESSES
        // ======================================

        UserAddress shippingAddress =
                findAddress(

                    userId,

                    request.shippingAddressId()
                );

        UserAddress billingAddress =
                findAddress(

                    userId,

                    request.billingAddressId()
                );

        // ======================================
        // LOCK CHECKOUT RESOURCES
        // ======================================

        checkoutLockService.lockResources(cart);

        // ======================================
        // CALCULATE CURRENT CART
        // ======================================

        CartResponse cartResponse =
                cartPricingService.calculate(cart);

        validateCart(cartResponse);

        // ======================================
        // RESOLVE SHIPPING METHOD
        // ======================================

        ShippingSelection shippingSelection =
                checkoutShippingService.resolveShipping(

                    request.shippingMethodId(),

                    cartResponse
                );

        ShippingQuoteResponse shippingQuote =
                shippingSelection.quote();

        BigDecimal shippingFee =
                shippingQuote.shippingFee();

        BigDecimal totalPrice =
                cartResponse.totalPrice()
                    .add(shippingFee);

        // ======================================
        // VALIDATE FINAL ORDER AMOUNT
        // ======================================

        validateOrderAmount(

            cartResponse,

            shippingFee,

            totalPrice
        );

        // ======================================
        // CREATE ORDER
        // ======================================

        Order order = createOrderEntity(

            cart,

            cartResponse,

            request,

            key,

            requestHash,

            shippingFee,

            totalPrice
        );

        Order savedOrder =
                orderRepository.saveAndFlush(order);

        promotionUsageService.reserve(
            savedOrder,
            cartResponse.promotion().appliedPromotion()
        );

        // ======================================
        // SAVE SNAPSHOTS
        // ======================================

        snapshotService.saveSnapshots(

            savedOrder,

            cartResponse,

            shippingAddress,

            billingAddress
        );

        // ======================================
        // CREATE SHIPMENT
        // ======================================

        shipmentCreationService.createShipment(

            savedOrder,

            shippingSelection.method(),

            shippingQuote
        );

        // ======================================
        // RESERVE STOCK
        // ======================================

        orderStockService.reserveStock(
                savedOrder.getId()
        );

        // ======================================
        // CREATE STATUS HISTORY
        // ======================================

        createInitialHistory(savedOrder);
        notificationEventService.orderCreated(savedOrder);

        // ======================================
        // CLEAR CUSTOMER CART
        // ======================================

        cartService.clearCart(userId);

        // ======================================
        // RETURN ORDER
        // ======================================

        return orderQueryService.buildResponse(
                savedOrder
        );
    }

    // ==========================================
    // CREATE ORDER ENTITY
    // ==========================================

    private Order createOrderEntity(

            Cart cart,

            CartResponse cartResponse,

            CreateOrderRequest request,

            String idempotencyKey,

            String requestHash,

            BigDecimal shippingFee,

            BigDecimal totalPrice
    ) {

        Order order = new Order();

        order.setUser(cart.getUser());

        order.setOrderNumber(
                orderNumberService.generateOrderNumber()
        );

        order.setIdempotencyKey(idempotencyKey);

        order.setRequestHash(requestHash);

        order.setStatus(
                OrderStatus.PENDING_PAYMENT
        );

        order.setPaymentStatus(
                PaymentStatus.PENDING
        );

        order.setStockStatus(
                OrderStockStatus.NOT_RESERVED
        );

        order.setCurrency("TRY");

        // ======================================
        // PRICE INFORMATION
        // ======================================

        order.setSubtotal(
                cartResponse.subtotal()
        );

        order.setDiscountAmount(
                cartResponse.discountAmount()
        );

        order.setPromotionDiscountAmount(
            cartResponse.promotionDiscountAmount()
        );

        var appliedPromotion = cartResponse.promotion().appliedPromotion();
        if (appliedPromotion != null) {
            order.setPromotionName(appliedPromotion.promotionName());
            order.setPromotionCode(appliedPromotion.code());
        }

        order.setPackagingFee(
                cartResponse.packagingFee()
        );

        order.setShippingFee(shippingFee);

        order.setTotalPrice(totalPrice);

        // ======================================
        // PREPARATION INFORMATION
        // ======================================

        order.setPreparationDays(
                cartResponse.preparationDays()
        );

        // ======================================
        // CUSTOMER INFORMATION
        // ======================================

        order.setCustomerNote(

            idempotencyService.normalizeNote(
                request.customerNote()
            )
        );

        order.setCustomerEmail(
                cart.getUser().getEmail()
        );

        // ======================================
        // PAYMENT EXPIRATION
        // ======================================

        order.setPaymentExpiresAt(

            Instant.now().plus(

                paymentExpirationMinutes,

                ChronoUnit.MINUTES
            )
        );

        return order;
    }

    // ==========================================
    // VALIDATE CART
    // ==========================================

    private void validateCart(CartResponse cart) {

        if (cart.empty()) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "CART_EMPTY",

                "Sepetiniz bos"
            );
        }

        if (!cart.checkoutAllowed()) {

            String message = cart.issues().isEmpty()

                    ? "Sepet siparis olusturmaya uygun degil"

                    : cart.issues().getFirst().message();

            throw new ApiException(

                HttpStatus.CONFLICT,

                "CHECKOUT_NOT_ALLOWED",

                message
            );
        }

        BigDecimal expectedTotal =

                cart.subtotal()

                    .subtract(cart.discountAmount())

                    .add(cart.packagingFee());

        if (expectedTotal.compareTo(
                cart.totalPrice()) != 0) {

            throw new IllegalStateException(
                "Sepet fiyat hesaplamasi tutarsiz"
            );
        }

        if (cart.subtotal().signum() < 0

                || cart.discountAmount().signum() < 0

                || cart.packagingFee().signum() < 0

                || cart.totalPrice().signum() < 0

                || cart.discountAmount()
                    .compareTo(cart.subtotal()) > 0) {

            throw new IllegalStateException(
                "Sepet finansal bilgileri gecersiz"
            );
        }
    }

    // ==========================================
    // VALIDATE FINAL ORDER AMOUNT
    // ==========================================

    private void validateOrderAmount(

            CartResponse cart,

            BigDecimal shippingFee,

            BigDecimal totalPrice
    ) {

        if (shippingFee == null

                || shippingFee.signum() < 0

                || shippingFee.stripTrailingZeros()
                    .scale() > 2) {

            throw new IllegalStateException(
                "Kargo ucreti gecersiz"
            );
        }

        if (cart.subtotal()
                    .compareTo(MAXIMUM_AMOUNT) > 0

                || cart.discountAmount()
                    .compareTo(MAXIMUM_AMOUNT) > 0

                || cart.packagingFee()
                    .compareTo(MAXIMUM_AMOUNT) > 0

                || totalPrice
                    .compareTo(MAXIMUM_AMOUNT) > 0) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "ORDER_AMOUNT_LIMIT_EXCEEDED",

                "Siparis tutari izin verilen siniri asiyor"
            );
        }

        if (totalPrice.signum() <= 0) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "INVALID_ORDER_TOTAL",

                "Siparis toplam tutari pozitif olmalidir"
            );
        }

        BigDecimal expectedTotal =

                cart.subtotal()

                    .subtract(cart.discountAmount())

                    .add(cart.packagingFee())

                    .add(shippingFee);

        if (expectedTotal.compareTo(totalPrice) != 0) {

            throw new IllegalStateException(
                "Siparis fiyat hesaplamasi tutarsiz"
            );
        }
    }

    // ==========================================
    // FIND CUSTOMER ADDRESS
    // ==========================================

    private UserAddress findAddress(

            Long userId,

            Long addressId
    ) {

        return addressRepository

            .findByIdAndUserId(

                addressId,

                userId
            )

            .orElseThrow(() ->

                new ApiException(

                    HttpStatus.NOT_FOUND,

                    "ADDRESS_NOT_FOUND",

                    "Siparis adresi bulunamadi"
                )
            );
    }

    // ==========================================
    // INITIAL STATUS HISTORY
    // ==========================================

    private void createInitialHistory(Order order) {

        OrderStatusHistory history =
                new OrderStatusHistory();

        history.setOrder(order);

        history.setPreviousStatus(null);

        history.setNewStatus(
                OrderStatus.PENDING_PAYMENT
        );

        history.setReason(
                "Siparis olusturuldu"
        );

        history.setChangedBy(
                order.getUser()
        );

        historyRepository.save(history);
    }

    // ==========================================
    // VALIDATE CONFIGURATION
    // ==========================================

    private void validateConfiguration() {

        if (paymentExpirationMinutes <= 0

                || paymentExpirationMinutes > 1440) {

            throw new IllegalStateException(
                "Checkout ayarlari gecersiz"
            );
        }
    }
}