package babyshop.service;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.returns.ReturnResponse;

import babyshop.entity.ReturnRequest;
import babyshop.entity.ReturnItem;
import babyshop.entity.ReturnShipment;
import babyshop.entity.User;

import babyshop.enums.ReturnStatus;
import babyshop.enums.ReturnItemStatus;
import babyshop.enums.ReturnShipmentStatus;
import babyshop.enums.ReturnHistorySource;

import babyshop.exception.ApiException;

import babyshop.repository.ReturnRequestRepository;
import babyshop.repository.ReturnItemRepository;
import babyshop.repository.ReturnShipmentRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReturnCancellationService {

    private final ReturnAccessService accessService;

    private final ReturnStateMachine stateMachine;

    private final ReturnRequestRepository returnRepository;

    private final ReturnItemRepository itemRepository;

    private final ReturnShipmentRepository shipmentRepository;

    private final ReturnHistoryService historyService;

    private final ReturnQueryService queryService;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ReturnResponse cancelCustomerReturn(

            Long userId,
            Long returnId,
            String reason) {

        User user = accessService.lockActiveCustomer(
                userId
        );

        ReturnRequest request =
                accessService.lockCustomerReturn(

                        userId,
                        returnId
                );

        if (request.getStatus()
                == ReturnStatus.CANCELLED) {

            return queryService.buildResponse(request);
        }

        if (!request.isCancellable()) {

            throw new ApiException(

                    HttpStatus.CONFLICT,

                    "RETURN_NOT_CANCELLABLE",

                    "Iade talebi iptal edilemez"
            );
        }

        String normalizedReason =
                validateReason(reason);

        stateMachine.validateTransition(

                request.getStatus(),

                ReturnStatus.CANCELLED
        );

        List<ReturnItem> items = itemRepository

                .findAllByReturnRequestIdForUpdate(
                        returnId
                );

        ReturnShipment shipment = shipmentRepository

                .findByReturnRequestIdForUpdate(returnId)

                .orElse(null);

        if (shipment != null
                && shipment.getStatus()
                    != ReturnShipmentStatus.CANCELLED
                && !shipment.isCancellable()) {

            throw new ApiException(

                    HttpStatus.CONFLICT,

                    "RETURN_SHIPMENT_NOT_CANCELLABLE",

                    "Kargoya verilen iade iptal edilemez"
            );
        }

        Instant now = Instant.now();

        for (ReturnItem item : items) {

            if (item.getReceivedQuantity() > 0
                    || item.getRestockedQuantity() > 0) {

                throw new ApiException(

                        HttpStatus.CONFLICT,

                        "RETURN_ITEM_ALREADY_RECEIVED",

                        "Teslim alinan iade kalemi iptal edilemez"
                );
            }

            if (item.getStatus()
                    != ReturnItemStatus.REJECTED) {

                item.setStatus(
                        ReturnItemStatus.CANCELLED
                );
            }
        }

        if (shipment != null
                && shipment.getStatus()
                    != ReturnShipmentStatus.CANCELLED) {

            shipment.setStatus(
                    ReturnShipmentStatus.CANCELLED
            );

            shipment.setCancelledAt(now);

            shipmentRepository.save(shipment);
        }

        ReturnStatus previousStatus =
                request.getStatus();

        request.setStatus(
                ReturnStatus.CANCELLED
        );

        request.setCancellationReason(
                normalizedReason
        );

        request.setCancelledAt(now);

        itemRepository.saveAll(items);

        returnRepository.saveAndFlush(request);

        historyService.record(

                request,

                previousStatus,

                ReturnStatus.CANCELLED,

                normalizedReason,

                ReturnHistorySource.CUSTOMER,

                user
        );

        return queryService.buildResponse(request);
    }

    private String validateReason(String reason) {

        if (reason == null
                || reason.isBlank()
                || reason.trim().length() > 500) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "INVALID_CANCELLATION_REASON",

                    "Gecerli bir iptal nedeni belirtilmeli"
            );
        }

        return reason.trim();
    }
}