package babyshop.service;

import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.shipping.ShipmentTrackingRequest;
import babyshop.dto.shipping.ShipmentResponse;

import babyshop.entity.Order;
import babyshop.entity.Shipment;
import babyshop.entity.User;

import babyshop.enums.OrderStatus;
import babyshop.enums.PaymentStatus;
import babyshop.enums.UserRole;
import babyshop.enums.ShipmentStatus;
import babyshop.enums.ShipmentHistorySource;

import babyshop.exception.ApiException;

import babyshop.repository.OrderRepository;
import babyshop.repository.ShipmentRepository;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ShipmentTrackingService {

    private static final String TRACKING_PLACEHOLDER =
            "{trackingNumber}";

    private final ShipmentRepository shipmentRepository;

    private final OrderRepository orderRepository;

    private final UserRepository userRepository;

    private final ShippingUrlService urlService;

    private final ShipmentHistoryService historyService;

    private final ShipmentQueryService queryService;

    // ==========================================
    // UPDATE TRACKING INFORMATION
    // ==========================================

    @Transactional
    public ShipmentResponse updateTracking(

            Long adminId,

            Long shipmentId,

            ShipmentTrackingRequest request
    ) {

        User admin = findActiveAdmin(adminId);

        // ======================================
        // LOCK ORDER FIRST
        // ======================================

        Shipment existingShipment =
                shipmentRepository.findById(shipmentId)

                    .orElseThrow(this::shipmentNotFound);

        Long orderId =
                existingShipment.getOrder().getId();

        Order order = orderRepository

                .findByIdForUpdate(orderId)

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "ORDER_NOT_FOUND",

                    "Siparis bulunamadi"
                ));

        // ======================================
        // LOCK SHIPMENT SECOND
        // ======================================

        Shipment shipment = shipmentRepository

                .findByIdForUpdate(shipmentId)

                .orElseThrow(this::shipmentNotFound);

        validateTrackingUpdate(order, shipment);

        String trackingNumber =
                request.trackingNumber().trim();

        if (!trackingNumber.matches(
                "[A-Za-z0-9_-]{1,150}")) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_TRACKING_NUMBER",

                "Kargo takip numarasi gecersiz"
            );
        }

        String trackingUrl = resolveTrackingUrl(

            shipment,

            trackingNumber,

            request.trackingUrl()
        );

        // ======================================
        // IDEMPOTENT UPDATE
        // ======================================

        if (Objects.equals(

                shipment.getTrackingNumber(),

                trackingNumber

            ) && Objects.equals(

                shipment.getTrackingUrl(),

                trackingUrl
            )) {

            return queryService.buildResponse(
                    shipment
            );
        }

        // ======================================
        // UPDATE TRACKING
        // ======================================

        shipment.setTrackingNumber(trackingNumber);

        shipment.setTrackingUrl(trackingUrl);

        Shipment savedShipment =
                shipmentRepository.saveAndFlush(
                    shipment
                );

        // ======================================
        // RECORD HISTORY
        // ======================================

        historyService.record(

            savedShipment,

            savedShipment.getStatus(),

            savedShipment.getStatus(),

            "Kargo takip bilgileri guncellendi",

            null,

            ShipmentHistorySource.ADMIN,

            admin
        );

        return queryService.buildResponse(
                savedShipment
        );
    }

    // ==========================================
    // VALIDATE UPDATE
    // ==========================================

    private void validateTrackingUpdate(

            Order order,

            Shipment shipment
    ) {

        if (order.getPaymentStatus()
                != PaymentStatus.PAID

                || order.getStatus()
                    == OrderStatus.CANCELLED

                || order.getStatus()
                    == OrderStatus.EXPIRED) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "ORDER_NOT_READY_FOR_SHIPMENT",

                "Siparis kargo islemlerine uygun degil"
            );
        }

        if (shipment.isTerminal()

                || shipment.getStatus()
                    == ShipmentStatus.RETURNING) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "SHIPMENT_TRACKING_UPDATE_NOT_ALLOWED",

                "Bu kargonun takip bilgileri degistirilemez"
            );
        }
    }

    // ==========================================
    // RESOLVE TRACKING URL
    // ==========================================

    private String resolveTrackingUrl(

            Shipment shipment,

            String trackingNumber,

            String requestedUrl
    ) {

        if (requestedUrl != null
                && !requestedUrl.isBlank()) {

            return validateUrlLength(

                urlService.normalizeHttpsUrl(
                    requestedUrl
                )
            );
        }

        String template = shipment

                .getShippingMethod()

                .getCarrier()

                .getTrackingUrlTemplate();

        if (template == null || template.isBlank()) {

            return null;
        }

        String trackingUrl = template.replace(

            TRACKING_PLACEHOLDER,

            trackingNumber
        );

        return validateUrlLength(

            urlService.normalizeHttpsUrl(
                trackingUrl
            )
        );
    }

    private String validateUrlLength(String url) {

        if (url != null && url.length() > 2048) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "TRACKING_URL_TOO_LONG",

                "Kargo takip baglantisi cok uzun"
            );
        }

        return url;
    }

    // ==========================================
    // FIND ADMIN
    // ==========================================

    private User findActiveAdmin(Long adminId) {

        User admin = userRepository

                .findById(adminId)

                .orElseThrow(this::accessDenied);

        if (!admin.isActive()

                || admin.getRole() != UserRole.ADMIN) {

            throw accessDenied();
        }

        return admin;
    }

    private ApiException accessDenied() {

        return new ApiException(

            HttpStatus.FORBIDDEN,

            "ACCESS_DENIED",

            "Bu islem icin yetkiniz bulunmuyor"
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