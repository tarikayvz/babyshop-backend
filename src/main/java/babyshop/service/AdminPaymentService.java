package babyshop.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.Payment;
import babyshop.entity.User;

import babyshop.enums.UserRole;

import babyshop.exception.ApiException;

import babyshop.dto.common.PageResponse;

import babyshop.dto.payment.AdminPaymentFilterRequest;
import babyshop.dto.payment.AdminPaymentSummaryResponse;
import babyshop.dto.payment.AdminPaymentResponse;
import babyshop.dto.payment.PaymentTransactionResponse;
import babyshop.dto.payment.PaymentWebhookEventResponse;
import babyshop.dto.payment.PaymentRefundResponse;

import babyshop.mapper.PaymentMapper;
import babyshop.mapper.PaymentTransactionMapper;
import babyshop.mapper.PaymentWebhookEventMapper;
import babyshop.mapper.PaymentRefundMapper;

import babyshop.repository.PaymentRepository;
import babyshop.repository.PaymentTransactionRepository;
import babyshop.repository.PaymentWebhookEventRepository;
import babyshop.repository.PaymentRefundRepository;
import babyshop.repository.UserRepository;

import babyshop.specification.AdminPaymentSpecification;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminPaymentService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final PaymentRepository paymentRepository;

    private final PaymentTransactionRepository
            transactionRepository;

    private final PaymentWebhookEventRepository
            webhookRepository;

    private final PaymentRefundRepository
            refundRepository;

    private final UserRepository userRepository;

    private final PaymentMapper paymentMapper;

    private final PaymentTransactionMapper
            transactionMapper;

    private final PaymentWebhookEventMapper
            webhookMapper;

    private final PaymentRefundMapper refundMapper;

    // ==========================================
    // GET ALL PAYMENTS
    // ==========================================

    public PageResponse<AdminPaymentSummaryResponse>
            getPayments(

                Long adminId,

                AdminPaymentFilterRequest filter

    ) {

        validateAdmin(adminId);

        validatePagination(

            filter.page(),

            filter.size()
        );

        PageRequest pageable = PageRequest.of(

            filter.page(),

            filter.size(),

            Sort.by(

                Sort.Order.desc("createdAt"),

                Sort.Order.desc("id")
            )
        );

        Page<AdminPaymentSummaryResponse> payments =
                paymentRepository

                    .findAll(

                        AdminPaymentSpecification.filter(
                            filter
                        ),

                        pageable
                    )

                    .map(
                        paymentMapper::toAdminSummaryResponse
                    );

        return PageResponse.from(payments);
    }

    // ==========================================
    // GET PAYMENT DETAIL
    // ==========================================

    public AdminPaymentResponse getPayment(

            Long adminId,

            Long paymentId

    ) {

        validateAdmin(adminId);

        Payment payment =
                findPayment(paymentId);

        return paymentMapper.toAdminResponse(

            payment,

            transactionRepository
                .findByPaymentIdOrderByCreatedAtAscIdAsc(
                    paymentId
                ),

            refundRepository
                .findByPaymentIdOrderByCreatedAtDescIdDesc(
                    paymentId
                )
        );
    }

    // ==========================================
    // GET TRANSACTIONS
    // ==========================================

    public PageResponse<PaymentTransactionResponse>
            getTransactions(

                Long adminId,

                Long paymentId,

                int page,

                int size

    ) {

        validateAdmin(adminId);

        findPayment(paymentId);

        validatePagination(page, size);

        return PageResponse.from(

            transactionRepository

                .findByPaymentId(

                    paymentId,

                    createPageRequest(page, size)
                )

                .map(transactionMapper::toResponse)
        );
    }

    // ==========================================
    // GET WEBHOOK EVENTS
    // ==========================================

    public PageResponse<PaymentWebhookEventResponse>
            getWebhooks(

                Long adminId,

                Long paymentId,

                int page,

                int size

    ) {

        validateAdmin(adminId);

        findPayment(paymentId);

        validatePagination(page, size);

        PageRequest pageable = PageRequest.of(

            page,

            size,

            Sort.by(

                Sort.Order.desc("receivedAt"),

                Sort.Order.desc("id")
            )
        );

        return PageResponse.from(

            webhookRepository

                .findByPaymentId(paymentId, pageable)

                .map(webhookMapper::toResponse)
        );
    }

    // ==========================================
    // GET REFUNDS
    // ==========================================

    public PageResponse<PaymentRefundResponse>
            getRefunds(

                Long adminId,

                Long paymentId,

                int page,

                int size

    ) {

        validateAdmin(adminId);

        findPayment(paymentId);

        validatePagination(page, size);

        return PageResponse.from(

            refundRepository

                .findByPaymentId(

                    paymentId,

                    createPageRequest(page, size)
                )

                .map(refundMapper::toResponse)
        );
    }

    // ==========================================
    // ADMIN VALIDATION
    // ==========================================

    public void validateAdmin(Long adminId) {

        User admin = userRepository.findById(adminId)

                .orElseThrow(() -> new ApiException(

                    HttpStatus.UNAUTHORIZED,

                    "USER_NOT_FOUND",

                    "Kullanici bulunamadi"
                ));

        if (!admin.isActive()

                || admin.getRole() != UserRole.ADMIN) {

            throw new ApiException(

                HttpStatus.FORBIDDEN,

                "PAYMENT_ACCESS_DENIED",

                "Odeme yonetimi icin yetkiniz yok"
            );
        }
    }

    // ==========================================
    // FIND PAYMENT
    // ==========================================

    private Payment findPayment(Long paymentId) {

        return paymentRepository

                .findById(paymentId)

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "PAYMENT_NOT_FOUND",

                    "Odeme bulunamadi"
                ));
    }

    // ==========================================
    // PAGINATION
    // ==========================================

    private void validatePagination(

            int page,

            int size

    ) {

        if (page < 0 || size < 1 || size > 100) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_PAGINATION",

                "Gecersiz sayfalama bilgileri"
            );
        }
    }

    private PageRequest createPageRequest(

            int page,

            int size

    ) {

        return PageRequest.of(

            page,

            size,

            Sort.by(

                Sort.Order.desc("createdAt"),

                Sort.Order.desc("id")
            )
        );
    }
}