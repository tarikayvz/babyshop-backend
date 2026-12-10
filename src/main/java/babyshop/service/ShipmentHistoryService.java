package babyshop.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.Shipment;
import babyshop.entity.ShipmentHistory;
import babyshop.entity.User;

import babyshop.enums.ShipmentStatus;
import babyshop.enums.ShipmentHistorySource;

import babyshop.repository.ShipmentHistoryRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ShipmentHistoryService {

    private final ShipmentHistoryRepository historyRepository;

    // ==========================================
    // RECORD HISTORY
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(

            Shipment shipment,

            ShipmentStatus previousStatus,

            ShipmentStatus newStatus,

            String description,

            String location,

            ShipmentHistorySource source,

            User changedBy
    ) {

        ShipmentHistory history =
                new ShipmentHistory();

        history.setShipment(shipment);

        history.setPreviousStatus(previousStatus);

        history.setNewStatus(newStatus);

        history.setDescription(
                normalizeNullable(description)
        );

        history.setLocation(
                normalizeNullable(location)
        );

        history.setSource(source);

        history.setChangedBy(changedBy);

        historyRepository.save(history);
    }

    // ==========================================
    // GET HISTORY
    // ==========================================

    @Transactional(readOnly = true)
    public List<ShipmentHistory> getHistory(
            Long shipmentId
    ) {

        return historyRepository

            .findByShipmentIdOrderByCreatedAtAscIdAsc(
                shipmentId
            );
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private String normalizeNullable(String value) {

        return value == null || value.isBlank()

                ? null

                : value.trim();
    }
}