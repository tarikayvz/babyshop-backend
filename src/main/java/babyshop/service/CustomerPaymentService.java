package babyshop.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.Payment;
import babyshop.entity.User;

import babyshop.enums.UserRole;

import babyshop.exception.ApiException;

import babyshop.dto.payment.PaymentResponse;
import babyshop.dto.payment.CustomerRefundResponse;

import babyshop.mapper.PaymentMapper;
import babyshop.mapper.PaymentRefundMapper;

import babyshop.repository.PaymentRepository;
import babyshop.repository.PaymentRefundRepository;
import babyshop.repository.OrderRepository;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerPaymentService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final PaymentRepository paymentRepository;

    private final PaymentRefundRepository refundRepository;

    private final OrderRepository orderRepository;

    private final UserRepository userRepository;

    private final PaymentMapper paymentMapper;

    private final PaymentRefundMapper refundMapper;

    // ==========================================
    // GET PAYMENT
    // ==========================================

    public PaymentResponse getPayment(

            Long userId,

            Long paymentId

    ) {

        validateCustomer(userId);

        Payment payment =
                findCustomerPayment(userId, paymentId);

        return paymentMapper.toResponse(payment);
    }

    // ==========================================
    // GET ORDER PAYMENTS
    // ==========================================

    public List<PaymentResponse> getOrderPayments(

            Long userId,

            Long orderId

    ) {

        validateCustomer(userId);

        orderRepository

                .findByIdAndUserId(orderId, userId)

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "ORDER_NOT_FOUND",

                    "Siparis bulunamadi"
                ));

        return paymentRepository

                .findByOrderIdOrderByCreatedAtDescIdDesc(
                    orderId
                )

                .stream()

                .map(paymentMapper::toResponse)

                .toList();
    }

    // ==========================================
    // GET PAYMENT REFUNDS
    // ==========================================

    public List<CustomerRefundResponse> getRefunds(

            Long userId,

            Long paymentId

    ) {

        validateCustomer(userId);

        findCustomerPayment(userId, paymentId);

        return refundRepository

                .findByPaymentIdOrderByCreatedAtDescIdDesc(
                    paymentId
                )

                .stream()

                .map(refundMapper::toCustomerResponse)

                .toList();
    }

    // ==========================================
    // PAYMENT OWNERSHIP
    // ==========================================

    private Payment findCustomerPayment(

            Long userId,

            Long paymentId

    ) {

        return paymentRepository

                .findByIdAndOrder_User_Id(

                    paymentId,

                    userId
                )

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "PAYMENT_NOT_FOUND",

                    "Odeme bulunamadi"
                ));
    }

    // ==========================================
    // CUSTOMER VALIDATION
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

                "Odeme bilgilerine erisim yetkiniz yok"
            );
        }
    }
}