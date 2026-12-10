package babyshop.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import babyshop.entity.Shipment;

import babyshop.enums.ShipmentStatus;

public interface ShipmentRepository

        extends JpaRepository<Shipment, Long>,

                JpaSpecificationExecutor<Shipment> {

    // ==========================================
    // BASIC QUERIES
    // ==========================================

    Optional<Shipment> findByOrderId(
            Long orderId
    );

    Optional<Shipment> findByShipmentNumber(
            String shipmentNumber
    );

    boolean existsByOrderId(
            Long orderId
    );

    boolean existsByShipmentNumber(
            String shipmentNumber
    );

    boolean existsByShippingMethodId(
            Long shippingMethodId
    );

    // ==========================================
    // CUSTOMER QUERIES
    // ==========================================

    Optional<Shipment> findByIdAndOrder_User_Id(

            Long shipmentId,

            Long userId
    );

    Optional<Shipment> findByOrderIdAndOrder_User_Id(

            Long orderId,

            Long userId
    );

    Page<Shipment> findByOrder_User_Id(

            Long userId,

            Pageable pageable
    );

    // ==========================================
    // ADMIN QUERIES
    // ==========================================

    Page<Shipment> findByStatus(

            ShipmentStatus status,

            Pageable pageable
    );

    Page<Shipment> findByCarrierCode(

            String carrierCode,

            Pageable pageable
    );

    Page<Shipment> findByShippingMethodId(

            Long shippingMethodId,

            Pageable pageable
    );

    List<Shipment> findByCarrierCodeAndTrackingNumber(

            String carrierCode,

            String trackingNumber
    );

    // ==========================================
    // STATISTICS
    // ==========================================

    long countByStatus(
            ShipmentStatus status
    );

    long countByCarrierCode(
            String carrierCode
    );

    @Query("""
        SELECT s.status, COUNT(s)
        FROM Shipment s
        GROUP BY s.status
        """)
    List<Object[]> countGroupedByStatus();

    // ==========================================
    // PESSIMISTIC LOCK
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT s
        FROM Shipment s
        WHERE s.id = :shipmentId
        """)
    Optional<Shipment> findByIdForUpdate(
            @Param("shipmentId") Long shipmentId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT s
        FROM Shipment s
        WHERE s.order.id = :orderId
        """)
    Optional<Shipment> findByOrderIdForUpdate(
            @Param("orderId") Long orderId
    );
}