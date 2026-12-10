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
import babyshop.dto.returns.ApproveReturnRequest;
import babyshop.dto.returns.ReturnItemApprovalRequest;
import babyshop.dto.returns.RejectReturnRequest;

import babyshop.entity.ReturnRequest;
import babyshop.entity.ReturnItem;
import babyshop.entity.User;

import babyshop.enums.ReturnStatus;
import babyshop.enums.ReturnItemStatus;
import babyshop.enums.ReturnHistorySource;

import babyshop.exception.ApiException;

import babyshop.repository.ReturnRequestRepository;
import babyshop.repository.ReturnItemRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReturnReviewService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final ReturnAccessService accessService;

    private final ReturnStateMachine stateMachine;

    private final ReturnRequestRepository returnRepository;

    private final ReturnItemRepository itemRepository;

    private final ReturnHistoryService historyService;

    private final ReturnQueryService queryService;

    // ==========================================
    // APPROVE RETURN
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminReturnResponse approveReturn(

            Long adminId,
            Long returnId,
            ApproveReturnRequest request) {

        User admin = accessService.lockActiveAdmin(
                adminId
        );

        ReturnRequest returnRequest =
                accessService.lockAdminReturn(returnId);

        validateReviewable(returnRequest);

        stateMachine.validateTransition(

                returnRequest.getStatus(),
                ReturnStatus.APPROVED
        );

        List<ReturnItem> items = itemRepository

                .findAllByReturnRequestIdForUpdate(
                        returnId
                );

        Map<Long, Integer> approvalQuantities =
                validateApprovalRequest(request, items);

        BigDecimal totalApprovedAmount =
                BigDecimal.ZERO;

        long totalApprovedQuantity = 0;

        for (ReturnItem item : items) {

            int approvedQuantity =
                    approvalQuantities.get(item.getId());

            validateItemApproval(

                    item,
                    approvedQuantity
            );

            item.setApprovedQuantity(
                    approvedQuantity
            );

            BigDecimal approvedAmount =
                    calculateApprovedAmount(

                            item,
                            approvedQuantity
                    );

            item.setApprovedRefundAmount(
                    approvedAmount
            );

            if (approvedQuantity == 0) {

                item.setStatus(
                        ReturnItemStatus.REJECTED
                );

            } else {

                item.setStatus(
                        ReturnItemStatus.APPROVED
                );
            }

            totalApprovedQuantity += approvedQuantity;

            totalApprovedAmount =
                    totalApprovedAmount.add(
                            approvedAmount
                    );
        }

        if (totalApprovedQuantity == 0) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "EMPTY_RETURN_APPROVAL",

                    "En az bir urun onaylanmali. "
                            + "Tumunu reddetmek icin ret islemini kullanin"
            );
        }

        if (totalApprovedAmount.compareTo(

                returnRequest.getRequestedRefundAmount()

        ) > 0) {

            throw new ApiException(

                    HttpStatus.CONFLICT,
                    "INVALID_APPROVED_REFUND_AMOUNT",
                    "Onaylanan tutar talep tutarini asamaz"
            );
        }

        Instant now = Instant.now();

        ReturnStatus previousStatus =
                returnRequest.getStatus();

        returnRequest.setStatus(
                ReturnStatus.APPROVED
        );

        returnRequest.setApprovedRefundAmount(
                totalApprovedAmount
        );

        returnRequest.setReviewedBy(admin);

        returnRequest.setReviewedAt(now);

        returnRequest.setApprovedAt(now);

        returnRequest.setAdminNote(

                normalizeNote(request.adminNote())
        );

        itemRepository.saveAll(items);

        returnRepository.saveAndFlush(returnRequest);

        historyService.record(

                returnRequest,

                previousStatus,

                ReturnStatus.APPROVED,

                "Iade talebi onaylandi. Onaylanan miktar: "
                        + totalApprovedQuantity,

                ReturnHistorySource.ADMIN,

                admin
        );

        return queryService.getAdminReturn(returnId);
    }

    // ==========================================
    // REJECT RETURN
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminReturnResponse rejectReturn(

            Long adminId,
            Long returnId,
            RejectReturnRequest request) {

        User admin = accessService.lockActiveAdmin(
                adminId
        );

        ReturnRequest returnRequest =
                accessService.lockAdminReturn(returnId);

        String reason = validateReason(
                request.reason()
        );

        if (returnRequest.getStatus()
                == ReturnStatus.REJECTED) {

            if (reason.equals(
                    returnRequest.getRejectionReason())) {

                return queryService.getAdminReturn(
                        returnId
                );
            }

            throw new ApiException(

                    HttpStatus.CONFLICT,
                    "RETURN_ALREADY_REJECTED",
                    "Iade talebi daha once reddedildi"
            );
        }

        validateReviewable(returnRequest);

        stateMachine.validateTransition(

                returnRequest.getStatus(),
                ReturnStatus.REJECTED
        );

        List<ReturnItem> items = itemRepository

                .findAllByReturnRequestIdForUpdate(
                        returnId
                );

        for (ReturnItem item : items) {

            item.setStatus(
                    ReturnItemStatus.REJECTED
            );

            item.setApprovedQuantity(0);

            item.setApprovedRefundAmount(
                    BigDecimal.ZERO
            );
        }

        ReturnStatus previousStatus =
                returnRequest.getStatus();

        Instant now = Instant.now();

        returnRequest.setStatus(
                ReturnStatus.REJECTED
        );

        returnRequest.setRejectionReason(reason);

        returnRequest.setReviewedBy(admin);

        returnRequest.setReviewedAt(now);

        returnRequest.setRejectedAt(now);

        returnRequest.setApprovedRefundAmount(
                BigDecimal.ZERO
        );

        itemRepository.saveAll(items);

        returnRepository.saveAndFlush(returnRequest);

        historyService.record(

                returnRequest,

                previousStatus,

                ReturnStatus.REJECTED,

                reason,

                ReturnHistorySource.ADMIN,

                admin
        );

        return queryService.getAdminReturn(returnId);
    }

    // ==========================================
    // APPROVAL VALIDATION
    // ==========================================

    private Map<Long, Integer> validateApprovalRequest(

            ApproveReturnRequest request,
            List<ReturnItem> items) {

        if (request == null
                || request.items() == null
                || items.isEmpty()
                || request.items().size() != items.size()) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "INVALID_RETURN_APPROVAL_ITEMS",

                    "Tum iade kalemleri icin onay miktari belirtilmeli"
            );
        }

        Map<Long, Integer> quantities =
                new HashMap<>();

        for (ReturnItemApprovalRequest item
                : request.items()) {

            if (item == null
                    || item.returnItemId() == null
                    || item.approvedQuantity() == null
                    || item.approvedQuantity() < 0) {

                throw new ApiException(

                        HttpStatus.BAD_REQUEST,

                        "INVALID_RETURN_APPROVAL_ITEM",

                        "Gecersiz iade onay kalemi"
                );
            }

            Integer previous = quantities.putIfAbsent(

                    item.returnItemId(),

                    item.approvedQuantity()
            );

            if (previous != null) {

                throw new ApiException(

                        HttpStatus.BAD_REQUEST,

                        "DUPLICATE_RETURN_APPROVAL_ITEM",

                        "Ayni iade kalemi tekrar gonderilemez"
                );
            }
        }

        for (ReturnItem item : items) {

            if (!quantities.containsKey(item.getId())) {

                throw new ApiException(

                        HttpStatus.BAD_REQUEST,

                        "INVALID_RETURN_APPROVAL_ITEM",

                        "Iade kalemi bu talebe ait degil veya eksik"
                );
            }
        }

        return quantities;
    }

    private void validateItemApproval(

            ReturnItem item,
            int approvedQuantity) {

        if (item.getStatus()
                != ReturnItemStatus.REQUESTED) {

            throw new ApiException(

                    HttpStatus.CONFLICT,

                    "RETURN_ITEM_NOT_REVIEWABLE",

                    "Iade kalemi incelemeye uygun degil"
            );
        }

        if (approvedQuantity < 0
                || approvedQuantity > item.getQuantity()) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "INVALID_APPROVED_QUANTITY",

                    "Onaylanan miktar talep miktarini asamaz"
            );
        }
    }

    // ==========================================
    // REFUND CALCULATION
    // ==========================================

    private BigDecimal calculateApprovedAmount(

            ReturnItem item,
            int approvedQuantity) {

        if (approvedQuantity == 0) {

            return BigDecimal.ZERO;
        }

        if (approvedQuantity == item.getQuantity()) {

            return item.getRequestedRefundAmount();
        }

        return item.getRequestedRefundAmount()

                .multiply(
                        BigDecimal.valueOf(
                                approvedQuantity
                        )
                )

                .divide(

                        BigDecimal.valueOf(
                                item.getQuantity()
                        ),

                        2,

                        RoundingMode.DOWN
                );
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private void validateReviewable(
            ReturnRequest request) {

        if (!request.isReviewable()) {

            throw new ApiException(

                    HttpStatus.CONFLICT,

                    "RETURN_NOT_REVIEWABLE",

                    "Iade talebi onay veya ret islemine uygun degil"
            );
        }
    }

    private String validateReason(String reason) {

        if (reason == null
                || reason.isBlank()
                || reason.trim().length() > 500) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "INVALID_REJECTION_REASON",

                    "Gecerli bir ret nedeni belirtilmeli"
            );
        }

        return reason.trim();
    }

    private String normalizeNote(String note) {

        return note == null || note.isBlank()

                ? null

                : note.trim();
    }
}