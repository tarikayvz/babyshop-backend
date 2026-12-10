package babyshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;

import babyshop.entity.ShipmentHistory;

import babyshop.enums.ShipmentStatus;
import babyshop.enums.ShipmentHistorySource;

public interface ShipmentHistoryRepository

        extends JpaRepository<ShipmentHistory, Long> {

    List<ShipmentHistory>
        findByShipmentIdOrderByCreatedAtAscIdAsc(
            Long shipmentId
        );

    List<ShipmentHistory>
        findByShipmentIdOrderByCreatedAtDescIdDesc(
            Long shipmentId
        );

    Optional<ShipmentHistory>
        findFirstByShipmentIdOrderByCreatedAtDescIdDesc(
            Long shipmentId
        );

    Page<ShipmentHistory> findByShipmentId(

            Long shipmentId,

            Pageable pageable
    );

    List<ShipmentHistory>
        findByShipmentIdAndNewStatusOrderByCreatedAtAscIdAsc(

            Long shipmentId,

            ShipmentStatus newStatus
        );

    List<ShipmentHistory>
        findByShipmentIdAndSourceOrderByCreatedAtAscIdAsc(

            Long shipmentId,

            ShipmentHistorySource source
        );

    long countByShipmentId(
            Long shipmentId
    );
}