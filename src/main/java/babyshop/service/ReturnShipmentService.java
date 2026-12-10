package babyshop.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.returns.AdminReturnResponse;
import babyshop.dto.returns.ReturnResponse;
import babyshop.dto.returns.CreateReturnShipmentRequest;
import babyshop.dto.returns.ReturnShipmentTrackingRequest;
import babyshop.dto.returns.ReturnShipmentStatusRequest;

import babyshop.entity.ReturnRequest;
import babyshop.entity.ReturnShipment;
import babyshop.entity.ShippingCarrier;
import babyshop.entity.User;

import babyshop.enums.ReturnStatus;
import babyshop.enums.ReturnShipmentStatus;
import babyshop.enums.ReturnHistorySource;

import babyshop.exception.ApiException;

import babyshop.repository.ReturnRequestRepository;
import babyshop.repository.ReturnShipmentRepository;
import babyshop.repository.ShippingCarrierRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReturnShipmentService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final ReturnAccessService accessService;

    private final ReturnStateMachine returnStateMachine;

    private final ReturnShipmentStateMachine shipmentStateMachine;

    private final ReturnRequestRepository returnRepository;

    private final ReturnShipmentRepository shipmentRepository;

    private final ShippingCarrierRepository carrierRepository;

    private final ShippingUrlService shippingUrlService;

    private final ReturnHistoryService historyService;

    private final ReturnQueryService queryService;

    // ==========================================
    // CREATE RETURN SHIPMENT
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminReturnResponse createShipment(

            Long adminId,
            Long returnId,
            CreateReturnShipmentRequest request) {

        User admin = accessService.lockActiveAdmin(
                adminId
        );

        ReturnRequest returnRequest =
                accessService.lockAdminReturn(returnId);

        if (shipmentRepository.existsByReturnRequestId(
                returnId)) {

            throw new ApiException(

                    HttpStatus.CONFLICT,

                    "RETURN_SHIPMENT_ALREADY_EXISTS",

                    "Bu iade icin kargo kaydi zaten mevcut"
            );
        }

        if (returnRequest.getStatus()
                != ReturnStatus.APPROVED) {

            throw new ApiException(

                    HttpStatus.CONFLICT,

                    "RETURN_NOT_APPROVED",

                    "Yalnizca onaylanan iadeler icin kargo olusturulabilir"
            );
        }

        returnStateMachine.validateTransition(

                returnRequest.getStatus(),

                ReturnStatus.AWAITING_SHIPMENT
        );

        ShippingCarrier carrier = carrierRepository

                .findByIdForUpdate(request.carrierId())

                .orElseThrow(() -> new ApiException(

                        HttpStatus.NOT_FOUND,

                        "SHIPPING_CARRIER_NOT_FOUND",

                        "Kargo firmasi bulunamadi"
                ));

        if (!carrier.isActive()) {

            throw new ApiException(

                    HttpStatus.CONFLICT,

                    "SHIPPING_CARRIER_INACTIVE",

                    "Kargo firmasi aktif degil"
            );
        }

        BigDecimal shippingFee =
                validateShippingFee(request.shippingFee());

        ReturnShipment shipment = new ReturnShipment();

        shipment.setReturnRequest(returnRequest);

        shipment.setCarrier(carrier);

        shipment.setCarrierName(
                carrier.getName()
        );

        shipment.setCarrierCode(
                carrier.getCode()
        );

        shipment.setReturnShippingCode(

                normalizeText(
                        request.returnShippingCode()
                )
        );

        shipment.setShippingFee(shippingFee);

        shipment.setCurrency(
                returnRequest.getCurrency()
        );

        shipment.setStatus(
                ReturnShipmentStatus.PENDING
        );

        shipmentRepository.saveAndFlush(shipment);

        changeReturnStatus(

                returnRequest,

                ReturnStatus.AWAITING_SHIPMENT,

                "Iade kargo bilgileri hazirlandi",

                ReturnHistorySource.ADMIN,

                admin
        );

        return queryService.getAdminReturn(returnId);
    }

    // ==========================================
    // CUSTOMER SUBMITS TRACKING NUMBER
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ReturnResponse submitCustomerTracking(

            Long userId,
            Long returnId,
            ReturnShipmentTrackingRequest request) {

        User customer =
                accessService.lockActiveCustomer(userId);

        ReturnRequest returnRequest =
                accessService.lockCustomerReturn(

                        userId,
                        returnId
                );

        ReturnShipment shipment =
                findShipmentForUpdate(returnId);

        String trackingNumber =
                validateTrackingNumber(
                        request.trackingNumber()
                );

        // Ayni takip numarasiyla tekrar gelen istek.

        if (returnRequest.getStatus()
                    == ReturnStatus.SHIPPED

                && trackingNumber.equals(
                        shipment.getTrackingNumber()
                )) {

            return queryService.buildResponse(
                    returnRequest
            );
        }

        if (returnRequest.getStatus()
                != ReturnStatus.AWAITING_SHIPMENT) {

            throw new ApiException(

                    HttpStatus.CONFLICT,

                    "RETURN_NOT_AWAITING_SHIPMENT",

                    "Iade kargo gonderimine uygun degil"
            );
        }

        if (shipment.getStatus()
                != ReturnShipmentStatus.PENDING) {

            throw new ApiException(

                    HttpStatus.CONFLICT,

                    "RETURN_SHIPMENT_NOT_PENDING",

                    "Iade kargo durumu uygun degil"
            );
        }

        // Musteriden gelen harici URL'lere guvenmiyoruz.

        if (normalizeText(request.trackingUrl()) != null) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "CUSTOM_TRACKING_URL_NOT_ALLOWED",

                    "Musteri ozel takip adresi belirleyemez"
            );
        }

        shipmentStateMachine.validateTransition(

                shipment.getStatus(),

                ReturnShipmentStatus.SHIPPED
        );

        returnStateMachine.validateTransition(

                returnRequest.getStatus(),

                ReturnStatus.SHIPPED
        );

        shipment.setTrackingNumber(trackingNumber);

        shipment.setTrackingUrl(

                buildTrackingUrl(
                        shipment,
                        trackingNumber
                )
        );

        shipment.setStatus(
                ReturnShipmentStatus.SHIPPED
        );

        shipment.setShippedAt(Instant.now());

        shipmentRepository.saveAndFlush(shipment);

        changeReturnStatus(

                returnRequest,

                ReturnStatus.SHIPPED,

                "Musteri iade kargosunu gonderdigini bildirdi",

                ReturnHistorySource.CUSTOMER,

                customer
        );

        return queryService.buildResponse(returnRequest);
    }

    // ==========================================
    // ADMIN UPDATE TRACKING
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminReturnResponse updateAdminTracking(

            Long adminId,
            Long returnId,
            ReturnShipmentTrackingRequest request) {

        User admin =
                accessService.lockActiveAdmin(adminId);

        ReturnRequest returnRequest =
                accessService.lockAdminReturn(returnId);

        ReturnShipment shipment =
                findShipmentForUpdate(returnId);

        if (returnRequest.getStatus()
                    != ReturnStatus.AWAITING_SHIPMENT

                && returnRequest.getStatus()
                    != ReturnStatus.SHIPPED) {

            throw new ApiException(

                    HttpStatus.CONFLICT,

                    "RETURN_TRACKING_UPDATE_NOT_ALLOWED",

                    "Iade takip bilgileri guncellenemez"
            );
        }

        if (shipment.isTerminal()) {

            throw new ApiException(

                    HttpStatus.CONFLICT,

                    "RETURN_SHIPMENT_TERMINAL",

                    "Tamamlanan kargo guncellenemez"
            );
        }

        String trackingNumber =
                validateTrackingNumber(
                        request.trackingNumber()
                );

        String trackingUrl =
                normalizeText(request.trackingUrl());

        if (trackingUrl == null) {

            trackingUrl = buildTrackingUrl(

                    shipment,
                    trackingNumber
            );

        } else {

            trackingUrl = shippingUrlService
                    .normalizeHttpsUrl(trackingUrl);
        }

        if (trackingUrl != null
                && trackingUrl.length() > 2048) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "INVALID_TRACKING_URL",

                    "Takip adresi cok uzun"
            );
        }

        shipment.setTrackingNumber(trackingNumber);

        shipment.setTrackingUrl(trackingUrl);

        shipmentRepository.saveAndFlush(shipment);

        historyService.record(

                returnRequest,

                returnRequest.getStatus(),

                returnRequest.getStatus(),

                "Iade kargo takip bilgileri guncellendi",

                ReturnHistorySource.ADMIN,

                admin
        );

        return queryService.getAdminReturn(returnId);
    }

    // ==========================================
    // ADMIN UPDATE SHIPMENT STATUS
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminReturnResponse updateShipmentStatus(

            Long adminId,
            Long returnId,
            ReturnShipmentStatusRequest request) {

        User admin =
                accessService.lockActiveAdmin(adminId);

        ReturnRequest returnRequest =
                accessService.lockAdminReturn(returnId);

        ReturnShipment shipment =
                findShipmentForUpdate(returnId);

        ReturnShipmentStatus targetStatus =
                request.status();

        if (targetStatus == null

                || targetStatus
                    == ReturnShipmentStatus.PENDING

                || targetStatus
                    == ReturnShipmentStatus.CANCELLED) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "INVALID_RETURN_SHIPMENT_STATUS",

                    "Bu kargo durumu manuel olarak ayarlanamaz"
            );
        }

        if (shipment.getStatus() == targetStatus) {

            return queryService.getAdminReturn(returnId);
        }

        shipmentStateMachine.validateTransition(

                shipment.getStatus(),

                targetStatus
        );

        validateReturnStatusForShipment(

                returnRequest,

                targetStatus
        );

        ReturnShipmentStatus previousShipmentStatus =
                shipment.getStatus();

        Instant now = Instant.now();

        shipment.setStatus(targetStatus);

        switch (targetStatus) {

            case SHIPPED -> {

                if (!shipment.hasTrackingNumber()) {

                    throw new ApiException(

                            HttpStatus.CONFLICT,

                            "RETURN_TRACKING_NUMBER_REQUIRED",

                            "Kargo takip numarasi gerekli"
                    );
                }

                shipment.setShippedAt(now);

                changeReturnStatus(

                        returnRequest,

                        ReturnStatus.SHIPPED,

                        "Iade kargoya verildi",

                        ReturnHistorySource.ADMIN,

                        admin
                );
            }

            case DELIVERED -> {

                shipment.setDeliveredAt(now);

                returnRequest.setReceivedAt(now);

                changeReturnStatus(

                        returnRequest,

                        ReturnStatus.RECEIVED,

                        "Iade kargosu teslim alindi",

                        ReturnHistorySource.ADMIN,

                        admin
                );
            }

            case IN_TRANSIT, DELIVERY_FAILED -> {

                // Ana iade durumu SHIPPED olarak kalir.
            }

            default -> throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "INVALID_RETURN_SHIPMENT_STATUS",

                    "Gecersiz iade kargo durumu"
            );
        }

        shipmentRepository.saveAndFlush(shipment);

        String description =

                "Iade kargo durumu: "
                + previousShipmentStatus
                + " -> "
                + targetStatus;

        historyService.record(

                returnRequest,

                returnRequest.getStatus(),

                returnRequest.getStatus(),

                description,

                ReturnHistorySource.ADMIN,

                admin
        );

        // Admin aciklamasi musterinin gecmisine
        // otomatik olarak aktarilmaz.

        if (normalizeText(request.description()) != null) {

            String note = request.description().trim();

            if (note.length() > 1000) {

                throw new ApiException(

                        HttpStatus.BAD_REQUEST,

                        "INVALID_SHIPMENT_DESCRIPTION",

                        "Kargo aciklamasi cok uzun"
                );
            }

            returnRequest.setAdminNote(note);

            returnRepository.save(returnRequest);
        }

        return queryService.getAdminReturn(returnId);
    }

    // ==========================================
    // STATUS SYNCHRONIZATION
    // ==========================================

    private void changeReturnStatus(

            ReturnRequest request,
            ReturnStatus targetStatus,
            String description,
            ReturnHistorySource source,
            User changedBy) {

        ReturnStatus previousStatus =
                request.getStatus();

        returnStateMachine.validateTransition(

                previousStatus,

                targetStatus
        );

        request.setStatus(targetStatus);

        returnRepository.saveAndFlush(request);

        historyService.record(

                request,

                previousStatus,

                targetStatus,

                description,

                source,

                changedBy
        );
    }

    private void validateReturnStatusForShipment(

            ReturnRequest request,
            ReturnShipmentStatus targetStatus) {

        if (targetStatus
                == ReturnShipmentStatus.SHIPPED) {

            if (request.getStatus()
                    != ReturnStatus.AWAITING_SHIPMENT) {

                throw invalidReturnStatus();
            }

        } else {

            if (request.getStatus()
                    != ReturnStatus.SHIPPED) {

                throw invalidReturnStatus();
            }
        }
    }

    // ==========================================
    // TRACKING URL
    // ==========================================

    private String buildTrackingUrl(

            ReturnShipment shipment,
            String trackingNumber) {

        ShippingCarrier carrier = shipment.getCarrier();

        if (carrier == null) {

            return null;
        }

        String template =
                carrier.getTrackingUrlTemplate();

        if (template == null || template.isBlank()) {

            return null;
        }

        String trackingUrl = template.replace(

                "{trackingNumber}",

                trackingNumber
        );

        if (trackingUrl.length() > 2048) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "INVALID_TRACKING_URL",

                    "Takip adresi cok uzun"
            );
        }

        return shippingUrlService.normalizeHttpsUrl(
                trackingUrl
        );
    }

    // ==========================================
    // VALIDATION HELPERS
    // ==========================================

    private ReturnShipment findShipmentForUpdate(
            Long returnId) {

        return shipmentRepository

                .findByReturnRequestIdForUpdate(
                        returnId
                )

                .orElseThrow(() -> new ApiException(

                        HttpStatus.NOT_FOUND,

                        "RETURN_SHIPMENT_NOT_FOUND",

                        "Iade kargo kaydi bulunamadi"
                ));
    }

    private String validateTrackingNumber(String value) {

        if (value == null
                || !value.matches("^[A-Za-z0-9_-]{1,150}$")) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "INVALID_TRACKING_NUMBER",

                    "Gecersiz kargo takip numarasi"
            );
        }

        return value;
    }

    private BigDecimal validateShippingFee(
            BigDecimal shippingFee) {

        if (shippingFee == null
                || shippingFee.signum() < 0

                || shippingFee.compareTo(
                        new BigDecimal("999999999999.99")
                ) > 0

                || shippingFee.stripTrailingZeros()
                        .scale() > 2) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "INVALID_RETURN_SHIPPING_FEE",

                    "Gecersiz iade kargo ucreti"
            );
        }

        return shippingFee.setScale(

                2,

                RoundingMode.UNNECESSARY
        );
    }

    private String normalizeText(String value) {

        return value == null || value.isBlank()

                ? null

                : value.trim();
    }

    private ApiException invalidReturnStatus() {

        return new ApiException(

                HttpStatus.CONFLICT,

                "INVALID_RETURN_STATUS_FOR_SHIPMENT",

                "Iade durumu kargo islemine uygun degil"
        );
    }
}