package babyshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;

import babyshop.entity.ReturnRequest;
import babyshop.enums.ReturnStatus;
import babyshop.enums.ReturnType;

import jakarta.persistence.LockModeType;

import java.math.BigDecimal;
import java.util.Collection;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import babyshop.enums.ReturnStatus;

public interface ReturnRequestRepository
        extends JpaRepository<ReturnRequest, Long>,
                JpaSpecificationExecutor<ReturnRequest> {

    Optional<ReturnRequest> findByReturnNumber(
            String returnNumber
    );

    boolean existsByReturnNumber(
            String returnNumber
    );

    Optional<ReturnRequest> findByIdAndUserId(
            Long id,
            Long userId
    );

    Optional<ReturnRequest> findByReturnNumberAndUserId(
            String returnNumber,
            Long userId
    );

    Optional<ReturnRequest> findByUserIdAndIdempotencyKey(
            Long userId,
            String idempotencyKey
    );

    List<ReturnRequest> findByOrderIdOrderByCreatedAtDescIdDesc(
            Long orderId
    );

    List<ReturnRequest>
        findByOrderIdAndUserIdOrderByCreatedAtDescIdDesc(
            Long orderId,
            Long userId
    );

    Page<ReturnRequest> findByUserId(
            Long userId,
            Pageable pageable
    );

    Page<ReturnRequest> findByUserIdAndStatus(
            Long userId,
            ReturnStatus status,
            Pageable pageable
    );

    Page<ReturnRequest> findByStatus(
            ReturnStatus status,
            Pageable pageable
    );

    Page<ReturnRequest> findByReturnType(
            ReturnType returnType,
            Pageable pageable
    );

    Page<ReturnRequest> findByStatusAndReturnType(
            ReturnStatus status,
            ReturnType returnType,
            Pageable pageable
    );

    long countByStatus(ReturnStatus status);

    long countByReturnType(ReturnType returnType);

    long countByUserId(Long userId);

    boolean existsByOrderId(Long orderId);

    // ==========================================
    // PESSIMISTIC LOCKING
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r
        FROM ReturnRequest r
        WHERE r.id = :returnId
        """)
    Optional<ReturnRequest> findByIdForUpdate(
            @Param("returnId") Long returnId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r
        FROM ReturnRequest r
        WHERE r.id = :returnId
          AND r.user.id = :userId
        """)
    Optional<ReturnRequest> findByIdAndUserIdForUpdate(
            @Param("returnId") Long returnId,
            @Param("userId") Long userId
    );

    // ==========================================
    // SCALAR QUERIES
    // ==========================================

    @Query("""
        SELECT r.order.id
        FROM ReturnRequest r
        WHERE r.id = :returnId
        """)
    Optional<Long> findOrderIdByReturnId(
            @Param("returnId") Long returnId
    );

    // ==========================================
    // STATISTICS
    // ==========================================

    @Query("""
        SELECT r.status, COUNT(r)
        FROM ReturnRequest r
        GROUP BY r.status
        """)
    List<Object[]> countGroupedByStatus();
    
    @Query("""
    	    SELECT r.returnType, COUNT(r)
    	    FROM ReturnRequest r
    	    GROUP BY r.returnType
    	    """)
    	List<Object[]> countGroupedByType();


    	@Query("""
    	    SELECT COALESCE(
    	        SUM(r.requestedRefundAmount), 0
    	    )
    	    FROM ReturnRequest r
    	    """)
    	BigDecimal sumRequestedRefundAmount();


    	@Query("""
    	    SELECT COALESCE(
    	        SUM(r.approvedRefundAmount), 0
    	    )
    	    FROM ReturnRequest r
    	    WHERE r.status NOT IN :excludedStatuses
    	    """)
    	BigDecimal sumApprovedRefundAmount(

    	        @Param("excludedStatuses")
    	        Collection<ReturnStatus> excludedStatuses
    	);


    	@Query("""
    	    SELECT COALESCE(
    	        SUM(r.refundedAmount), 0
    	    )
    	    FROM ReturnRequest r
    	    """)
    	BigDecimal sumRefundedAmount();


    	@Query("""
    	    SELECT COALESCE(
    	        SUM(
    	            r.approvedRefundAmount
    	            - r.refundedAmount
    	        ), 0
    	    )
    	    FROM ReturnRequest r
    	    WHERE r.status IN :statuses
    	      AND r.approvedRefundAmount > r.refundedAmount
    	    """)
    	BigDecimal sumPendingRefundAmount(

    	        @Param("statuses")
    	        Collection<ReturnStatus> statuses
    	);
}