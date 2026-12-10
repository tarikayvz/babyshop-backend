package babyshop.service;

import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.Order;
import babyshop.entity.Payment;
import babyshop.entity.PaymentTransaction;
import babyshop.entity.User;

import babyshop.enums.OrderStatus;
import babyshop.enums.OrderStockStatus;
import babyshop.enums.PaymentStatus;
import babyshop.enums.PaymentAttemptStatus;
import babyshop.enums.PaymentProviderType;
import babyshop.enums.PaymentTransactionType;
import babyshop.enums.ProviderPaymentStatus;
import babyshop.enums.UserRole;

import babyshop.exception.ApiException;

import babyshop.repository.OrderRepository;
import babyshop.repository.PaymentRepository;
import babyshop.repository.PaymentTransactionRepository;
import babyshop.repository.UserRepository;

import babyshop.mapper.PaymentMapper;

import babyshop.payment.PaymentProviderFactory;

import babyshop.payment.dto.PaymentInitializationContext;
import babyshop.payment.dto.ProviderInitializeRequest;
import babyshop.payment.dto.ProviderInitializeResult;

import babyshop.dto.payment.InitializePaymentResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentInitializationTransactionService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final List<PaymentAttemptStatus>
            BLOCKING_STATUSES = List.of(

                PaymentAttemptStatus.PENDING,

                PaymentAttemptStatus.PROCESSING,

                PaymentAttemptStatus.REQUIRES_REVIEW,

                PaymentAttemptStatus.SUCCEEDED,

                PaymentAttemptStatus.REFUND_PENDING,

                PaymentAttemptStatus.PARTIALLY_REFUNDED,

                PaymentAttemptStatus.REFUNDED
            );

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final UserRepository userRepository;

    private final OrderRepository orderRepository;

    private final PaymentRepository paymentRepository;

    private final PaymentTransactionRepository
            transactionRepository;

    private final PaymentNumberService numberService;

    private final PaymentIdempotencyService
            idempotencyService;

    private final PaymentTransactionService
            paymentTransactionService;

    private final PaymentProviderFactory providerFactory;

    private final PaymentMapper paymentMapper;

    @Value("${app.payment.callback-url}")
    private String callbackUrl;

    // ==========================================
    // PREPARE PAYMENT
    // ==========================================

    @Transactional
    public PaymentInitializationContext preparePayment(

            Long userId,

            Long orderId,

            String idempotencyKey

    ) {

        validateCustomer(userId);

        String key =
                idempotencyService.validateKey(
                    idempotencyKey
                );

        Order order = orderRepository

                .findByIdAndUserIdForUpdate(
                    orderId,
                    userId
                )

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "ORDER_NOT_FOUND",

                    "Siparis bulunamadi"
                ));

        Payment existing = idempotencyService

                .findExistingPayment(
                    orderId,
                    key
                )

                .orElse(null);

        if (existing != null) {

            return existingContext(existing);
        }

        validateOrder(order);

        if (paymentRepository.existsByOrderIdAndStatusIn(

                orderId,

                BLOCKING_STATUSES

        )) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "PAYMENT_ALREADY_EXISTS",

                "Siparis icin devam eden veya tamamlanan odeme mevcut"
            );
        }

        PaymentProviderType provider =
                providerFactory.getDefaultProviderType();

        providerFactory.getProvider(provider);

        Payment payment = new Payment();

        payment.setOrder(order);

        payment.setProvider(provider);

        payment.setPaymentNumber(
                numberService.generatePaymentNumber()
        );

        payment.setIdempotencyKey(key);

        payment.setStatus(
                PaymentAttemptStatus.PROCESSING
        );

        payment.setAmount(order.getTotalPrice());

        payment.setCurrency(order.getCurrency());

        payment.setExpiresAt(
                order.getPaymentExpiresAt()
        );

        Payment savedPayment =
                paymentRepository.saveAndFlush(payment);

        PaymentTransaction transaction =
                paymentTransactionService.createTransaction(

                    savedPayment,

                    PaymentTransactionType.INITIALIZE,

                    savedPayment.getAmount(),

                    "Odeme oturumu baslatiliyor"
                );

        ProviderInitializeRequest providerRequest =
                new ProviderInitializeRequest(

                    savedPayment.getPaymentNumber(),

                    order.getOrderNumber(),

                    savedPayment.getAmount(),

                    savedPayment.getCurrency(),

                    order.getCustomerEmail(),

                    callbackUrl,

                    savedPayment.getExpiresAt()
                );

        return new PaymentInitializationContext(

                savedPayment.getId(),

                order.getId(),

                transaction.getId(),

                provider,

                true,

                providerRequest,

                null
        );
    }

    // ==========================================
    // COMPLETE INITIALIZATION
    // ==========================================

    @Transactional
    public InitializePaymentResponse completeInitialization(

            PaymentInitializationContext context,

            ProviderInitializeResult result

    ) {

        Order order = orderRepository

                .findByIdForUpdate(context.orderId())

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "ORDER_NOT_FOUND",

                    "Siparis bulunamadi"
                ));

        Payment payment =
                lockPayment(context.paymentId());

        if (payment.getStatus()
                != PaymentAttemptStatus.PROCESSING) {

            return buildResponse(payment);
        }

        PaymentTransaction transaction =
                findTransaction(context);

        if (result == null || result.status() == null) {

            markReview(

                payment,

                transaction,

                "INVALID_PROVIDER_RESPONSE"
            );

            return buildResponse(payment);
        }

        payment.setProviderPaymentId(
                result.providerPaymentId()
        );

        payment.setProviderSessionId(
                result.providerSessionId()
        );

        switch (result.status()) {

            case PENDING -> {

                if (!isValidCheckoutUrl(
                        payment.getProvider(),
                        result.checkoutUrl())) {

                    markReview(

                        payment,

                        transaction,

                        "INVALID_CHECKOUT_URL"
                    );

                    break;
                }

                if (order.getStatus()
                        != OrderStatus.PENDING_PAYMENT

                        || order.getPaymentStatus()
                            != PaymentStatus.PENDING

                        || order.getStockStatus()
                            != OrderStockStatus.RESERVED

                        || payment.isExpired()) {

                    markReview(

                        payment,

                        transaction,

                        "ORDER_NO_LONGER_PAYABLE"
                    );

                    break;
                }

                payment.setCheckoutUrl(
                        result.checkoutUrl()
                );

                payment.setStatus(
                        PaymentAttemptStatus.PENDING
                );

                payment.setFailureCode(null);

                payment.setFailureMessage(null);

                paymentTransactionService.markSucceeded(

                    transaction,

                    result.providerPaymentId()
                );
            }

            case FAILED, CANCELLED, EXPIRED -> {

                PaymentAttemptStatus status =
                        switch (result.status()) {

                            case CANCELLED ->
                                PaymentAttemptStatus.CANCELLED;

                            case EXPIRED ->
                                PaymentAttemptStatus.EXPIRED;

                            default ->
                                PaymentAttemptStatus.FAILED;
                        };

                payment.setStatus(status);

                payment.setCheckoutUrl(null);

                payment.setFailureCode(
                        "PROVIDER_INITIALIZATION_FAILED"
                );

                payment.setFailureMessage(
                        "Odeme oturumu olusturulamadi"
                );

                paymentTransactionService.markFailed(

                    transaction,

                    payment.getFailureCode(),

                    payment.getFailureMessage()
                );
            }

            case SUCCEEDED, UNKNOWN -> {

                markReview(

                    payment,

                    transaction,

                    "PAYMENT_VERIFICATION_REQUIRED"
                );
            }
        }

        paymentRepository.saveAndFlush(payment);

        return buildResponse(payment);
    }

    // ==========================================
    // UNKNOWN INITIALIZATION
    // ==========================================

    @Transactional
    public InitializePaymentResponse markInitializationUnknown(

            PaymentInitializationContext context

    ) {

        orderRepository

                .findByIdForUpdate(context.orderId())

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "ORDER_NOT_FOUND",

                    "Siparis bulunamadi"
                ));

        Payment payment =
                lockPayment(context.paymentId());

        if (payment.getStatus()
                == PaymentAttemptStatus.PROCESSING) {

            PaymentTransaction transaction =
                    findTransaction(context);

            markReview(

                payment,

                transaction,

                "PROVIDER_CONNECTION_UNKNOWN"
            );
        }

        return buildResponse(payment);
    }

    // ==========================================
    // EXISTING PAYMENT
    // ==========================================

    private PaymentInitializationContext existingContext(
            Payment payment
    ) {

        return new PaymentInitializationContext(

                payment.getId(),

                payment.getOrder().getId(),

                null,

                payment.getProvider(),

                false,

                null,

                buildResponse(payment)
        );
    }

    // ==========================================
    // BUILD RESPONSE
    // ==========================================

    private InitializePaymentResponse buildResponse(
            Payment payment
    ) {

        Order order = payment.getOrder();

        boolean checkoutAllowed =

                payment.getStatus()
                    == PaymentAttemptStatus.PENDING

                && !payment.isExpired()

                && order.getStatus()
                    == OrderStatus.PENDING_PAYMENT

                && order.getPaymentStatus()
                    == PaymentStatus.PENDING

                && order.getStockStatus()
                    == OrderStockStatus.RESERVED;

        String checkoutUrl = checkoutAllowed

                ? payment.getCheckoutUrl()

                : null;

        return paymentMapper.toInitializeResponse(

                payment,

                checkoutUrl
        );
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

        if (!user.isActive()

                || user.getRole() != UserRole.CUSTOMER) {

            throw new ApiException(

                HttpStatus.FORBIDDEN,

                "PAYMENT_ACCESS_DENIED",

                "Odeme islemi icin yetkiniz yok"
            );
        }
    }

    // ==========================================
    // VALIDATE ORDER
    // ==========================================

    private void validateOrder(Order order) {

        if (order.getStatus()
                != OrderStatus.PENDING_PAYMENT) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "ORDER_NOT_PAYABLE",

                "Siparis odemeye uygun degil"
            );
        }

        if (order.getPaymentStatus()
                != PaymentStatus.PENDING) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "INVALID_ORDER_PAYMENT_STATUS",

                "Siparis odeme durumu uygun degil"
            );
        }

        if (order.getStockStatus()
                != OrderStockStatus.RESERVED) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "ORDER_STOCK_NOT_RESERVED",

                "Siparis stok rezervasyonu bulunamadi"
            );
        }

        if (order.getPaymentExpiresAt() == null

                || !Instant.now().isBefore(
                    order.getPaymentExpiresAt())) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "ORDER_PAYMENT_EXPIRED",

                "Siparis odeme suresi dolmus"
            );
        }

        if (order.getTotalPrice() == null

                || order.getTotalPrice().signum() <= 0

                || !"TRY".equals(order.getCurrency())) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "INVALID_ORDER_AMOUNT",

                "Gecersiz siparis tutari"
            );
        }
    }

    // ==========================================
    // LOCK PAYMENT
    // ==========================================

    private Payment lockPayment(Long paymentId) {

        return paymentRepository

                .findByIdForUpdate(paymentId)

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "PAYMENT_NOT_FOUND",

                    "Odeme bulunamadi"
                ));
    }

    // ==========================================
    // FIND TRANSACTION
    // ==========================================

    private PaymentTransaction findTransaction(
            PaymentInitializationContext context
    ) {

        return transactionRepository

                .findByIdAndPaymentId(

                    context.transactionId(),

                    context.paymentId()
                )

                .orElseThrow(() -> new IllegalStateException(

                    "Payment transaction not found"
                ));
    }

    // ==========================================
    // REQUIRES REVIEW
    // ==========================================

    private void markReview(

            Payment payment,

            PaymentTransaction transaction,

            String errorCode

    ) {

        payment.setStatus(
                PaymentAttemptStatus.REQUIRES_REVIEW
        );

        payment.setCheckoutUrl(null);

        payment.setFailureCode(errorCode);

        payment.setFailureMessage(
                "Odeme sonucu dogrulanmali"
        );

        paymentTransactionService.markUnknown(

                transaction,

                errorCode,

                payment.getFailureMessage()
        );

        paymentRepository.save(payment);
    }

    // ==========================================
    // CHECKOUT URL VALIDATION
    // ==========================================

    private boolean isValidCheckoutUrl(

            PaymentProviderType provider,

            String checkoutUrl

    ) {

        if (checkoutUrl == null

                || checkoutUrl.isBlank()

                || checkoutUrl.length() > 2048) {

            return false;
        }

        try {

            java.net.URI uri =
                    java.net.URI.create(checkoutUrl);

            if (uri.getHost() == null

                    || uri.getUserInfo() != null) {

                return false;
            }

            if (provider == PaymentProviderType.MOCK) {

                return "http".equalsIgnoreCase(
                            uri.getScheme()
                        )

                        && "localhost".equalsIgnoreCase(
                            uri.getHost()
                        )

                        && uri.getPort() == 3000;
            }

            // Gercek saglayicilar eklendiginde
            // saglayiciya ozel domain allowlist uygulanacak.

            return false;

        } catch (IllegalArgumentException exception) {

            return false;
        }
    }
}