package babyshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.stereotype.Repository;

import babyshop.entity.PaymentTransaction;

import babyshop.enums.PaymentTransactionType;
import babyshop.enums.PaymentTransactionStatus;

@Repository
public interface PaymentTransactionRepository

        extends JpaRepository<PaymentTransaction, Long> {

    // ==========================================
    // PAYMENT TRANSACTIONS
    // ==========================================

    List<PaymentTransaction>
            findByPaymentIdOrderByCreatedAtAscIdAsc(

                Long paymentId
            );

    Page<PaymentTransaction> findByPaymentId(

            Long paymentId,

            Pageable pageable
    );

    Optional<PaymentTransaction> findByIdAndPaymentId(

            Long id,

            Long paymentId
    );

    // ==========================================
    // TRANSACTION TYPE
    // ==========================================

    List<PaymentTransaction>
            findByPaymentIdAndTransactionTypeOrderByIdAsc(

                Long paymentId,

                PaymentTransactionType transactionType
            );

    Optional<PaymentTransaction>
            findFirstByPaymentIdAndTransactionTypeOrderByCreatedAtDescIdDesc(

                Long paymentId,

                PaymentTransactionType transactionType
            );

    // ==========================================
    // TRANSACTION STATUS
    // ==========================================

    Page<PaymentTransaction> findByStatus(

            PaymentTransactionStatus status,

            Pageable pageable
    );

    boolean existsByPaymentIdAndTransactionTypeAndStatus(

            Long paymentId,

            PaymentTransactionType transactionType,

            PaymentTransactionStatus status
    );

    // ==========================================
    // PROVIDER TRANSACTION
    // ==========================================

    List<PaymentTransaction>
            findByPaymentIdAndProviderTransactionId(

                Long paymentId,

                String providerTransactionId
            );

    // ==========================================
    // STATISTICS
    // ==========================================

    long countByPaymentId(
            Long paymentId
    );

    long countByStatus(
            PaymentTransactionStatus status
    );
}