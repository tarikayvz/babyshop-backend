package babyshop.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;

import babyshop.entity.ReturnItem;
import babyshop.enums.ReturnItemStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReturnItemRepository
        extends JpaRepository<ReturnItem, Long> {

    List<ReturnItem> findByReturnRequestIdOrderByIdAsc(
            Long returnRequestId
    );

    List<ReturnItem> findByReturnRequestIdInOrderByIdAsc(
            Collection<Long> returnRequestIds
    );

    Optional<ReturnItem> findByIdAndReturnRequestId(
            Long id,
            Long returnRequestId
    );

    List<ReturnItem> findByOrderItemIdOrderByIdAsc(
            Long orderItemId
    );

    List<ReturnItem> findByReturnRequestIdAndStatus(
            Long returnRequestId,
            ReturnItemStatus status
    );

    boolean existsByOrderItemId(
            Long orderItemId
    );

    long countByReturnRequestId(
            Long returnRequestId
    );

    // ==========================================
    // RETURN QUANTITY QUERIES
    // ==========================================

    @Query("""
        SELECT COALESCE(SUM(i.quantity), 0)
        FROM ReturnItem i
        WHERE i.orderItem.id = :orderItemId
          AND i.status = :status
        """)
    Long sumRequestedQuantityByOrderItemIdAndStatus(
            @Param("orderItemId") Long orderItemId,
            @Param("status") ReturnItemStatus status
    );

    @Query("""
        SELECT COALESCE(SUM(i.approvedQuantity), 0)
        FROM ReturnItem i
        WHERE i.orderItem.id = :orderItemId
          AND i.status IN :statuses
        """)
    Long sumApprovedQuantityByOrderItemIdAndStatuses(
            @Param("orderItemId") Long orderItemId,
            @Param("statuses")
            Collection<ReturnItemStatus> statuses
    );

    @Query("""
        SELECT COALESCE(SUM(i.restockedQuantity), 0)
        FROM ReturnItem i
        WHERE i.orderItem.id = :orderItemId
        """)
    Long sumRestockedQuantityByOrderItemId(
            @Param("orderItemId") Long orderItemId
    );

    // ==========================================
    // PESSIMISTIC LOCKING
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT i
        FROM ReturnItem i
        WHERE i.id = :itemId
          AND i.returnRequest.id = :returnId
        """)
    Optional<ReturnItem> findByIdAndReturnRequestIdForUpdate(
            @Param("itemId") Long itemId,
            @Param("returnId") Long returnId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT i
        FROM ReturnItem i
        WHERE i.returnRequest.id = :returnId
        ORDER BY i.id ASC
        """)
    List<ReturnItem> findAllByReturnRequestIdForUpdate(
            @Param("returnId") Long returnId
    );
    
    @Query("""
    	    SELECT COALESCE(
    	        SUM(
    	            CASE
    	                WHEN i.status IN :waitingStatuses
    	                    THEN i.approvedQuantity
    	                WHEN i.status IN :acceptedStatuses
    	                    THEN i.receivedQuantity
    	                ELSE 0
    	            END
    	        ), 0
    	    )
    	    FROM ReturnItem i
    	    WHERE i.orderItem.id = :orderItemId
    	    """)
    	Long sumAllocatedReturnQuantity(

    	        @Param("orderItemId")
    	        Long orderItemId,

    	        @Param("waitingStatuses")
    	        java.util.Collection<ReturnItemStatus> waitingStatuses,

    	        @Param("acceptedStatuses")
    	        java.util.Collection<ReturnItemStatus> acceptedStatuses
    	);
}