package babyshop.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.returns.AdminReturnResponse;
import babyshop.dto.returns.InspectReturnRequest;
import babyshop.dto.returns.ReturnItemInspectionRequest;

import babyshop.entity.ReturnRequest;
import babyshop.entity.ReturnItem;
import babyshop.entity.ReturnShipment;
import babyshop.entity.User;

import babyshop.enums.ReturnStatus;
import babyshop.enums.ReturnItemStatus;
import babyshop.enums.ReturnItemCondition;
import babyshop.enums.ReturnShipmentStatus;
import babyshop.enums.ReturnHistorySource;
import babyshop.enums.ReturnType;

import babyshop.exception.ApiException;

import babyshop.repository.ReturnRequestRepository;
import babyshop.repository.ReturnItemRepository;
import babyshop.repository.ReturnShipmentRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReturnInspectionService {

    private final ReturnAccessService accessService;

    private final ReturnStateMachine stateMachine;

    private final ReturnRequestRepository returnRepository;

    private final ReturnItemRepository itemRepository;

    private final ReturnShipmentRepository shipmentRepository;

    private final ReturnHistoryService historyService;

    private final ReturnQueryService queryService;

    // ==========================================
    // START INSPECTION
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminReturnResponse startInspection(

            Long adminId,
            Long returnId) {

        User admin = accessService.lockActiveAdmin(
                adminId
        );

        ReturnRequest request =
                accessService.lockAdminReturn(returnId);

        if (request.getStatus()
                == ReturnStatus.INSPECTING) {

            return queryService.getAdminReturn(returnId);
        }

        if (request.getStatus()
                != ReturnStatus.RECEIVED) {

            throw conflict(
                    "RETURN_NOT_RECEIVED",
                    "Iade henuz teslim alinmadi"
            );
        }

        ReturnShipment shipment = shipmentRepository

                .findByReturnRequestIdForUpdate(returnId)

                .orElseThrow(() -> conflict(

                        "RETURN_SHIPMENT_NOT_FOUND",
                        "Iade kargosu bulunamadi"
                ));

        if (shipment.getStatus()
                != ReturnShipmentStatus.DELIVERED) {

            throw conflict(

                    "RETURN_SHIPMENT_NOT_DELIVERED",
                    "Iade kargosu teslim edilmedi"
            );
        }

        changeStatus(

                request,
                ReturnStatus.INSPECTING,
                "Iade urunlerinin incelemesi baslatildi",
                admin
        );

        return queryService.getAdminReturn(returnId);
    }

    // ==========================================
    // INSPECT RETURN ITEMS
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminReturnResponse inspectReturn(

            Long adminId,
            Long returnId,
            InspectReturnRequest inspection) {

        User admin =
                accessService.lockActiveAdmin(adminId);

        ReturnRequest request =
                accessService.lockAdminReturn(returnId);

        if (request.getStatus()
                != ReturnStatus.INSPECTING) {

            throw conflict(

                    "RETURN_NOT_INSPECTING",
                    "Iade inceleme durumunda degil"
            );
        }

        List<ReturnItem> items = itemRepository

                .findAllByReturnRequestIdForUpdate(
                        returnId
                );

        List<ReturnItem> approvedItems = items.stream()

                .filter(item -> item.getStatus()
                        == ReturnItemStatus.APPROVED)

                .toList();

        Map<Long, ReturnItemInspectionRequest> inspections =
                validateInspection(
                        inspection,
                        approvedItems
                );

        BigDecimal totalAcceptedAmount =
                BigDecimal.ZERO;

        long totalAcceptedQuantity = 0;

        Instant now = Instant.now();

        for (ReturnItem item : approvedItems) {

            ReturnItemInspectionRequest result =
                    inspections.get(item.getId());

            validateItemInspection(item, result);

            int receivedQuantity =
                    result.receivedQuantity();

            item.setReceivedQuantity(receivedQuantity);

            item.setItemCondition(
                    result.itemCondition()
            );

            item.setInspectionNote(

                    normalizeText(
                            result.inspectionNote()
                    )
            );

            item.setInspectedAt(now);

            if (Boolean.TRUE.equals(result.accepted())) {

                BigDecimal acceptedAmount =
                        calculateAcceptedAmount(

                                item,
                                receivedQuantity
                        );

                item.setApprovedRefundAmount(
                        acceptedAmount
                );

                item.setStatus(
                        ReturnItemStatus.ACCEPTED
                );

                totalAcceptedQuantity +=
                        receivedQuantity;

                totalAcceptedAmount =
                        totalAcceptedAmount.add(
                                acceptedAmount
                        );

            } else {

                item.setApprovedRefundAmount(
                        BigDecimal.ZERO
                );

                item.setStatus(
                        ReturnItemStatus.REJECTED
                );
            }
        }

        request.setApprovedRefundAmount(
                totalAcceptedAmount
        );

        if (normalizeText(inspection.adminNote()) != null) {

            request.setAdminNote(
                    inspection.adminNote().trim()
            );
        }

        itemRepository.saveAll(items);
        itemRepository.flush();

        ReturnStatus targetStatus;

        if (totalAcceptedQuantity == 0) {

            targetStatus =
                    ReturnStatus.REQUIRES_REVIEW;

        } else if (request.getReturnType()
                == ReturnType.REFUND) {

            targetStatus =
                    ReturnStatus.REFUND_PENDING;

        } else {

            targetStatus =
                    ReturnStatus.EXCHANGE_PENDING;
        }

        changeStatus(

                request,

                targetStatus,

                "Urun incelemesi tamamlandi. "
                        + "Kabul edilen miktar: "
                        + totalAcceptedQuantity,

                admin
        );

        return queryService.getAdminReturn(returnId);
    }

    // ==========================================
    // VALIDATION
    // ==========================================

    private Map<Long, ReturnItemInspectionRequest>
            validateInspection(

                    InspectReturnRequest request,
                    List<ReturnItem> approvedItems) {

        if (request == null
                || request.items() == null
                || approvedItems.isEmpty()
                || request.items().size()
                    != approvedItems.size()) {

            throw badRequest(

                    "INVALID_INSPECTION_ITEMS",
                    "Tum onaylanan kalemler incelenmeli"
            );
        }

        Map<Long, ReturnItemInspectionRequest> result =
                new HashMap<>();

        for (ReturnItemInspectionRequest item
                : request.items()) {

            if (item == null
                    || item.returnItemId() == null) {

                throw badRequest(

                        "INVALID_INSPECTION_ITEM",
                        "Gecersiz inceleme kalemi"
                );
            }

            if (result.putIfAbsent(
                    item.returnItemId(), item) != null) {

                throw badRequest(

                        "DUPLICATE_INSPECTION_ITEM",
                        "Ayni kalem tekrar incelenemez"
                );
            }
        }

        for (ReturnItem item : approvedItems) {

            if (!result.containsKey(item.getId())) {

                throw badRequest(

                        "MISSING_INSPECTION_ITEM",
                        "Inceleme kalemi eksik veya gecersiz"
                );
            }
        }

        return result;
    }

    private void validateItemInspection(

            ReturnItem item,
            ReturnItemInspectionRequest result) {

        if (item.isInspected()) {

            throw conflict(

                    "RETURN_ITEM_ALREADY_INSPECTED",
                    "Urun daha once incelendi"
            );
        }

        if (result.receivedQuantity() == null
                || result.receivedQuantity() < 0

                || result.receivedQuantity()
                    > item.getApprovedQuantity()) {

            throw badRequest(

                    "INVALID_RECEIVED_QUANTITY",
                    "Teslim alinan miktar gecersiz"
            );
        }

        if (result.itemCondition() == null
                || result.accepted() == null) {

            throw badRequest(

                    "INVALID_INSPECTION_RESULT",
                    "Inceleme sonucu belirtilmeli"
            );
        }

        if (result.receivedQuantity() > 0

                && result.itemCondition()
                    == ReturnItemCondition.NOT_INSPECTED) {

            throw badRequest(

                    "ITEM_CONDITION_REQUIRED",
                    "Urunun fiziksel durumu belirtilmeli"
            );
        }

        if (Boolean.TRUE.equals(result.accepted())

                && result.receivedQuantity() == 0) {

            throw badRequest(

                    "RETURN_ITEM_NOT_RECEIVED",
                    "Teslim alinmayan urun kabul edilemez"
            );
        }

        if (!result.accepted()

                && normalizeText(
                        result.inspectionNote()
                ) == null) {

            throw badRequest(

                    "INSPECTION_NOTE_REQUIRED",
                    "Reddedilen urun icin aciklama gerekli"
            );
        }
    }

    // ==========================================
    // REFUND AMOUNT
    // ==========================================

    private BigDecimal calculateAcceptedAmount(

            ReturnItem item,
            int receivedQuantity) {

        if (receivedQuantity
                == item.getApprovedQuantity()) {

            return item.getApprovedRefundAmount();
        }

        return item.getApprovedRefundAmount()

                .multiply(
                        BigDecimal.valueOf(receivedQuantity)
                )

                .divide(

                        BigDecimal.valueOf(
                                item.getApprovedQuantity()
                        ),

                        2,

                        RoundingMode.DOWN
                );
    }

    // ==========================================
    // STATUS MANAGEMENT
    // ==========================================

    private void changeStatus(

            ReturnRequest request,
            ReturnStatus targetStatus,
            String description,
            User admin) {

        ReturnStatus previousStatus =
                request.getStatus();

        stateMachine.validateTransition(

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
                ReturnHistorySource.ADMIN,
                admin
        );
    }

    private String normalizeText(String value) {

        return value == null || value.isBlank()

                ? null

                : value.trim();
    }

    private ApiException conflict(
            String code, String message) {

        return new ApiException(
                HttpStatus.CONFLICT,
                code,
                message
        );
    }

    private ApiException badRequest(
            String code, String message) {

        return new ApiException(
                HttpStatus.BAD_REQUEST,
                code,
                message
        );
    }
}