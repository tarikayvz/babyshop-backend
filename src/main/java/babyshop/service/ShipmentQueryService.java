package babyshop.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import babyshop.dto.common.PageResponse;
import babyshop.dto.shipping.ShipmentResponse;
import babyshop.dto.shipping.ShipmentSummaryResponse;

import babyshop.entity.Shipment;
import babyshop.entity.ShipmentHistory;

import babyshop.enums.ShipmentStatus;

import babyshop.exception.ApiException;

import babyshop.mapper.ShipmentMapper;

import babyshop.repository.ShipmentRepository;
import babyshop.repository.ShipmentHistoryRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ShipmentQueryService {

    private final ShipmentRepository shipmentRepository;

    private final ShipmentHistoryRepository historyRepository;

    private final ShipmentMapper shipmentMapper;

    // ==========================================
    // CUSTOMER SHIPMENT BY ID
    // ==========================================

    @Transactional(readOnly = true)
    public ShipmentResponse getCustomerShipment(

            Long userId,

            Long shipmentId
    ) {

        Shipment shipment = shipmentRepository

            .findByIdAndOrder_User_Id(
                shipmentId,
                userId
            )

            .orElseThrow(this::shipmentNotFound);

        return buildResponse(shipment);
    }

    // ==========================================
    // CUSTOMER SHIPMENT BY ORDER
    // ==========================================

    @Transactional(readOnly = true)
    public ShipmentResponse getCustomerShipmentByOrder(

            Long userId,

            Long orderId
    ) {

        Shipment shipment = shipmentRepository

            .findByOrderIdAndOrder_User_Id(
                orderId,
                userId
            )

            .orElseThrow(this::shipmentNotFound);

        return buildResponse(shipment);
    }

    // ==========================================
    // CUSTOMER SHIPMENT LIST
    // ==========================================

    @Transactional(readOnly = true)
    public PageResponse<ShipmentSummaryResponse>
            getCustomerShipments(

                Long userId,

                int page,

                int size
    ) {

        Pageable pageable = createPageable(
                page,
                size
        );

        Page<ShipmentSummaryResponse> result =
                shipmentRepository

                    .findByOrder_User_Id(
                        userId,
                        pageable
                    )

                    .map(
                        shipmentMapper::toSummaryResponse
                    );

        return PageResponse.from(result);
    }

    // ==========================================
    // ADMIN SHIPMENT DETAIL
    // ==========================================

    @Transactional(readOnly = true)
    public ShipmentResponse getAdminShipment(
            Long shipmentId
    ) {

        Shipment shipment = shipmentRepository

                .findById(shipmentId)

                .orElseThrow(this::shipmentNotFound);

        return buildResponse(shipment);
    }

    // ==========================================
    // ADMIN SHIPMENT BY ORDER
    // ==========================================

    @Transactional(readOnly = true)
    public ShipmentResponse getAdminShipmentByOrder(
            Long orderId
    ) {

        Shipment shipment = shipmentRepository

                .findByOrderId(orderId)

                .orElseThrow(this::shipmentNotFound);

        return buildResponse(shipment);
    }

    // ==========================================
    // ADMIN SHIPMENT LIST
    // ==========================================

    @Transactional(readOnly = true)
    public PageResponse<ShipmentSummaryResponse>
            getAdminShipments(

                ShipmentStatus status,

                int page,

                int size
    ) {

        Pageable pageable = createPageable(
                page,
                size
        );

        Page<Shipment> shipments;

        if (status == null) {

            shipments = shipmentRepository.findAll(
                    pageable
            );

        } else {

            shipments = shipmentRepository.findByStatus(

                status,

                pageable
            );
        }

        return PageResponse.from(

            shipments.map(
                shipmentMapper::toSummaryResponse
            )
        );
    }

    // ==========================================
    // BUILD RESPONSE
    // ==========================================

    @Transactional(readOnly = true)
    public ShipmentResponse buildResponse(
            Shipment shipment
    ) {

        List<ShipmentHistory> histories =
                historyRepository

                    .findByShipmentIdOrderByCreatedAtAscIdAsc(
                        shipment.getId()
                    );

        return shipmentMapper.toResponse(

            shipment,

            histories
        );
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private Pageable createPageable(
            int page,
            int size
    ) {

        if (page < 0 || size < 1 || size > 100) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_PAGINATION",

                "Gecersiz sayfalama parametreleri"
            );
        }

        return PageRequest.of(

            page,

            size,

            Sort.by(
                Sort.Direction.DESC,
                "createdAt",
                "id"
            )
        );
    }

    private ApiException shipmentNotFound() {

        return new ApiException(

            HttpStatus.NOT_FOUND,

            "SHIPMENT_NOT_FOUND",

            "Kargo kaydi bulunamadi"
        );
    }
}