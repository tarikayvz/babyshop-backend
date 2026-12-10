package babyshop.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.shipping.ShippingQuoteResponse;

import babyshop.entity.Order;
import babyshop.entity.Shipment;
import babyshop.entity.ShipmentHistory;
import babyshop.entity.ShippingMethod;

import babyshop.enums.ShipmentStatus;
import babyshop.enums.ShipmentHistorySource;

import babyshop.exception.ApiException;

import babyshop.repository.ShipmentRepository;
import babyshop.repository.ShipmentHistoryRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ShipmentCreationService {

    private final ShipmentRepository shipmentRepository;

    private final ShipmentHistoryRepository historyRepository;

    private final ShipmentNumberService numberService;

    // ==========================================
    // CREATE SHIPMENT
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public Shipment createShipment(

            Order order,

            ShippingMethod method,

            ShippingQuoteResponse quote
    ) {

        if (shipmentRepository.existsByOrderId(
                order.getId())) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "SHIPMENT_ALREADY_EXISTS",

                "Bu siparis icin kargo kaydi zaten mevcut"
            );
        }

        if (!method.getId().equals(
                quote.shippingMethodId())

                || order.getShippingFee()
                    .compareTo(quote.shippingFee()) != 0

                || !order.getCurrency()
                    .equals(quote.currency())) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "SHIPMENT_PRICE_MISMATCH",

                "Siparis ve kargo bilgileri uyusmuyor"
            );
        }

        Shipment shipment = new Shipment();

        // ==========================================
        // RELATIONSHIPS
        // ==========================================

        shipment.setOrder(order);

        shipment.setShippingMethod(method);

        shipment.setShipmentNumber(
                numberService.generateShipmentNumber()
        );

        // ==========================================
        // CARRIER SNAPSHOT
        // ==========================================

        shipment.setCarrierName(
                quote.carrierName()
        );

        shipment.setCarrierCode(
                quote.carrierCode()
        );

        shipment.setShippingMethodName(
                quote.shippingMethodName()
        );

        shipment.setShippingMethodCode(
                quote.shippingMethodCode()
        );

        // ==========================================
        // PRICE SNAPSHOT
        // ==========================================

        shipment.setShippingFee(
                quote.shippingFee()
        );

        shipment.setCurrency(
                quote.currency()
        );

        shipment.setFreeShipping(
                quote.freeShipping()
        );

        // ==========================================
        // DELIVERY INFORMATION
        // ==========================================

        shipment.setMinDeliveryDays(
                quote.minDeliveryDays()
        );

        shipment.setMaxDeliveryDays(
                quote.maxDeliveryDays()
        );

        shipment.setStatus(
                ShipmentStatus.PENDING
        );

        Shipment savedShipment =
                shipmentRepository.saveAndFlush(
                    shipment
                );

        // ==========================================
        // INITIAL STATUS HISTORY
        // ==========================================

        ShipmentHistory history =
                new ShipmentHistory();

        history.setShipment(savedShipment);

        history.setPreviousStatus(null);

        history.setNewStatus(
                ShipmentStatus.PENDING
        );

        history.setDescription(
                "Kargo kaydi olusturuldu"
        );

        history.setSource(
                ShipmentHistorySource.SYSTEM
        );

        history.setChangedBy(null);

        historyRepository.save(history);

        return savedShipment;
    }
}