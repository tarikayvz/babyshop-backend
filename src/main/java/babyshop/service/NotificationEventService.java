package babyshop.service;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import babyshop.entity.Order;
import babyshop.entity.Payment;
import babyshop.entity.ReturnRequest;

import babyshop.enums.NotificationType;
import babyshop.enums.OrderStatus;
import babyshop.enums.ReturnStatus;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class NotificationEventService {

    private final NotificationCreationService creationService;
    private final CommerceMailService commerceMailService;

    // ==========================================
    // ORDER CREATED
    // ==========================================

    public void orderCreated(Order order) {
        commerceMailService.orderCreated(order);

        sendOrderNotification(

            order,

            NotificationType.ORDER_CREATED,

            "Siparisiniz olusturuldu",

            "Siparisiniz basariyla olusturuldu. "
                + "Odeme isleminizi tamamlayabilirsiniz.",

            "CREATED"
        );
    }

    // ==========================================
    // ORDER STATUS
    // ==========================================

    public void orderStatusChanged(Order order) {
        commerceMailService.orderStatusChanged(order);

        OrderStatus status = order.getStatus();

        switch (status) {

            case CONFIRMED -> sendOrderNotification(
                order,
                NotificationType.ORDER_CONFIRMED,
                "Siparisiniz onaylandi",
                "Odemeniz alindi ve siparisiniz onaylandi.",
                status.name()
            );

            case PREPARING -> sendOrderNotification(
                order,
                NotificationType.ORDER_STATUS_CHANGED,
                "Siparisiniz hazirlaniyor",
                "Siparisiniz hazirlanmaya baslandi.",
                status.name()
            );

            case READY_TO_SHIP -> sendOrderNotification(
                order,
                NotificationType.ORDER_STATUS_CHANGED,
                "Siparisiniz kargoya hazir",
                "Siparisiniz paketlendi.",
                status.name()
            );

            case SHIPPED -> sendOrderNotification(
                order,
                NotificationType.SHIPMENT_SHIPPED,
                "Siparisiniz kargoya verildi",
                "Kargo takip bilgilerinizi inceleyebilirsiniz.",
                status.name()
            );

            case DELIVERED -> sendOrderNotification(
                order,
                NotificationType.SHIPMENT_DELIVERED,
                "Siparisiniz teslim edildi",
                "Bizi tercih ettiginiz icin tesekkur ederiz.",
                status.name()
            );

            case CANCELLED -> sendOrderNotification(
                order,
                NotificationType.ORDER_CANCELLED,
                "Siparisiniz iptal edildi",
                "Siparisiniz iptal edildi.",
                status.name()
            );

            case EXPIRED -> sendOrderNotification(
                order,
                NotificationType.ORDER_EXPIRED,
                "Odeme sureniz doldu",
                "Odeme tamamlanmadigi icin siparisiniz kapatildi.",
                status.name()
            );

            default -> {
                // Bildirim gerektirmeyen durum
            }
        }
    }

    // ==========================================
    // PAYMENT
    // ==========================================

    public void paymentSucceeded(Payment payment) {
        commerceMailService.paymentSucceeded(payment);

        Order order = payment.getOrder();

        creationService.create(

            order.getUser().getId(),

            NotificationType.PAYMENT_SUCCESS,

            "Odemeniz basarili",

            "Odeme isleminiz basariyla tamamlandi.",

            order.getId(),

            "PAYMENT_" + payment.getId() + "_SUCCESS"
        );
    }

    public void paymentFailed(Payment payment) {
        commerceMailService.paymentFailed(payment);

        Order order = payment.getOrder();

        creationService.create(

            order.getUser().getId(),

            NotificationType.PAYMENT_FAILED,

            "Odeme basarisiz",

            "Odemeniz tamamlanamadi. Tekrar deneyebilirsiniz.",

            order.getId(),

            "PAYMENT_" + payment.getId() + "_FAILED"
        );
    }

    public void paymentRefunded(
            Payment payment,
            Long refundId,
            BigDecimal amount) {
        commerceMailService.paymentRefunded(payment, refundId, amount);

        Order order = payment.getOrder();

        creationService.create(

            order.getUser().getId(),

            NotificationType.PAYMENT_REFUNDED,

            "Para iadeniz tamamlandi",

            amount.toPlainString()
                + " TL tutarindaki odemeniz iade edildi.",

            order.getId(),

            "PAYMENT_REFUND_" + refundId
        );
    }

    // ==========================================
    // RETURN
    // ==========================================

    public void returnStatusChanged(
            ReturnRequest returnRequest) {

        ReturnStatus status = returnRequest.getStatus();

        String title;
        String message;

        switch (status) {

            case REQUESTED -> {
                title = "Iade talebiniz alindi";
                message = "Iade talebiniz incelenecek.";
            }

            case APPROVED -> {
                title = "Iade talebiniz onaylandi";
                message = "Iade isleminiz onaylandi.";
            }

            case REJECTED -> {
                title = "Iade talebiniz reddedildi";
                message = "Iade detaylarini inceleyebilirsiniz.";
            }

            case AWAITING_SHIPMENT -> {
                title = "Iade kargo bilgileriniz hazir";
                message = "Urununuzu kargoya verebilirsiniz.";
            }

            case RECEIVED -> {
                title = "Iade urununuz teslim alindi";
                message = "Urununuz incelenecek.";
            }

            case REFUND_PENDING -> {
                title = "Para iadeniz hazirlaniyor";
                message = "Iade odemeniz isleme alindi.";
            }

            case EXCHANGED -> {
                title = "Degisim urununuz gonderildi";
                message = "Yeni urununuz kargoya verildi.";
            }

            case COMPLETED -> {
                title = "Iade veya degisim tamamlandi";
                message = "Talebiniz basariyla tamamlandi.";
            }

            case CANCELLED -> {
                title = "Iade talebiniz iptal edildi";
                message = "Iade talebiniz kapatildi.";
            }

            default -> {
                return;
            }
        }

        creationService.create(

            returnRequest.getUser().getId(),

            NotificationType.RETURN_STATUS_CHANGED,

            title,

            message,

            returnRequest.getId(),

            "RETURN_" + returnRequest.getId()
                + "_" + status.name()
        );
    }

    // ==========================================
    // FAVORITE PRODUCT
    // ==========================================

    public void productPriceDropped(

            Long userId,
            Long productId,
            String productName,
            BigDecimal oldPrice,
            BigDecimal newPrice,
            String changeEventId) {

        if (newPrice.compareTo(oldPrice) >= 0) {
            return;
        }

        creationService.create(

            userId,

            NotificationType.PRODUCT_PRICE_DROPPED,

            "Favori urununuz indirime girdi",

            productName + ": "
                + oldPrice.toPlainString()
                + " TL yerine "
                + newPrice.toPlainString()
                + " TL.",

            productId,

            "PRICE_DROP_" + productId
                + "_" + changeEventId
        );
    }

    public void productBackInStock(

            Long userId,
            Long productId,
            String productName,
            String changeEventId) {

        creationService.create(

            userId,

            NotificationType.PRODUCT_BACK_IN_STOCK,

            "Favori urununuz yeniden stokta",

            productName + " yeniden stoklarimizda.",

            productId,

            "BACK_IN_STOCK_" + productId
                + "_" + changeEventId
        );
    }

    // ==========================================
    // HELPER
    // ==========================================

    private void sendOrderNotification(

            Order order,

            NotificationType type,

            String title,

            String message,

            String event) {

        creationService.create(

            order.getUser().getId(),

            type,

            title,

            message + " Siparis no: "
                + order.getOrderNumber(),

            order.getId(),

            "ORDER_" + order.getId() + "_" + event
        );
    }
}
