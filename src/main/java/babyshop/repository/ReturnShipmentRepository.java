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

import babyshop.entity.ReturnShipment;
import babyshop.enums.ReturnShipmentStatus;

import jakarta.persistence.LockModeType;

public interface ReturnShipmentRepository
        extends JpaRepository<ReturnShipment, Long>,
                JpaSpecificationExecutor<ReturnShipment> {

    Optional<ReturnShipment> findByReturnRequestId(
            Long returnRequestId
    );

    Optional<ReturnShipment> findByIdAndReturnRequest_User_Id(
            Long id,
            Long userId
    );

    Optional<ReturnShipment>
        findByReturnRequestIdAndReturnRequest_User_Id(
            Long returnRequestId,
            Long userId
    );

    boolean existsByReturnRequestId(
            Long returnRequestId
    );

    List<ReturnShipment> findByCarrierCodeAndTrackingNumber(
            String carrierCode,
            String trackingNumber
    );

    Page<ReturnShipment> findByStatus(
            ReturnShipmentStatus status,
            Pageable pageable
    );

    Page<ReturnShipment> findByCarrierId(
            Long carrierId,
            Pageable pageable
    );

    long countByStatus(
            ReturnShipmentStatus status
    );

    // ==========================================
    // PESSIMISTIC LOCKING
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT s
        FROM ReturnShipment s
        WHERE s.id = :shipmentId
        """)
    Optional<ReturnShipment> findByIdForUpdate(
            @Param("shipmentId") Long shipmentId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT s
        FROM ReturnShipment s
        WHERE s.returnRequest.id = :returnId
        """)
    Optional<ReturnShipment> findByReturnRequestIdForUpdate(
            @Param("returnId") Long returnId
    );

    @Query("""
        SELECT s.returnRequest.id
        FROM ReturnShipment s
        WHERE s.id = :shipmentId
        """)
    Optional<Long> findReturnRequestIdByShipmentId(
            @Param("shipmentId") Long shipmentId
    );
}