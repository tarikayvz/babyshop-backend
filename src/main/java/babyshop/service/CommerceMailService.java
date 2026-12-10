package babyshop.service;

import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import babyshop.entity.Order;
import babyshop.entity.Payment;
import babyshop.entity.ReturnRequest;
import babyshop.entity.Shipment;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class CommerceMailService {
    private final MailOutboxService mailOutboxService;

    public void orderCreated(Order order) {
        send(order, "Siparisiniz olusturuldu", "Toplam: " + order.getTotalPrice() + " " + order.getCurrency() + "\nOdemenizi tamamlayabilirsiniz.", "ORDER_CREATED_" + order.getId());
    }

    public void orderStatusChanged(Order order) {
        String message = switch (order.getStatus()) {
            case PREPARING -> "Siparisiniz hazirlaniyor.";
            case READY_TO_SHIP -> "Siparisiniz kargoya hazir.";
            case CANCELLED -> "Siparisiniz iptal edildi.";
            case EXPIRED -> "Odeme sureniz doldu.";
            default -> null;
        };
        // CONFIRMED: payment success; SHIPPED/DELIVERED: shipment event.
        if (message != null) send(order, message, message, "ORDER_STATUS_" + order.getId() + "_" + order.getStatus().name());
    }

    public void paymentSucceeded(Payment payment) {
        send(payment.getOrder(), "Odemeniz alindi", "Odeme numarasi: " + payment.getPaymentNumber() + "\nTutar: " + payment.getAmount() + " " + payment.getCurrency(), "PAYMENT_SUCCESS_" + payment.getId());
    }

    public void paymentFailed(Payment payment) {
        send(payment.getOrder(), "Odeme basarisiz", "Odeme numarasi: " + payment.getPaymentNumber() + "\nSiparisiniz uygunsa yeniden deneyebilirsiniz.", "PAYMENT_FAILED_" + payment.getId());
    }

    public void paymentRefunded(Payment payment, Long refundId, BigDecimal amount) {
        send(payment.getOrder(), "Para iadeniz tamamlandi", "Iade tutari: " + amount + " " + payment.getCurrency() + "\nBankaniza yansima suresi degisebilir.", "PAYMENT_REFUND_" + refundId);
    }

    public void returnStatusChanged(ReturnRequest request, Long historyId) {
        String message = switch (request.getStatus()) {
            case REQUESTED -> "Iade talebiniz alindi.";
            case APPROVED -> "Iade talebiniz onaylandi.";
            case REJECTED -> "Iade talebiniz reddedildi.";
            case AWAITING_SHIPMENT -> "Iade kargonuz bekleniyor.";
            case SHIPPED -> "Iade kargonuz yola cikti.";
            case RECEIVED -> "Iade urununuz teslim alindi.";
            case INSPECTING -> "Iade urununuz inceleniyor.";
            case REFUND_PENDING -> "Para iadeniz isleme alindi.";
            case REFUNDED -> "Para iadeniz tamamlandi.";
            case EXCHANGE_PENDING -> "Degisim isleminiz hazirlaniyor.";
            case EXCHANGED -> "Degisim isleminiz gerceklestirildi.";
            case COMPLETED -> "Iade veya degisim sureciniz tamamlandi.";
            case CANCELLED -> "Iade talebiniz iptal edildi.";
            case REQUIRES_REVIEW -> "Talebiniz ek incelemeye alindi.";
        };
        send(request.getOrder(), "Iade bilgilendirmesi", message + "\nIade numarasi: " + request.getReturnNumber(), "RETURN_HISTORY_" + historyId);
    }

    public void shipmentStatusChanged(Shipment shipment) {
        String message = switch (shipment.getStatus()) {
            case SHIPPED -> "Siparisiniz kargoya verildi.";
            case IN_TRANSIT -> "Kargonuz yolda.";
            case OUT_FOR_DELIVERY -> "Kargonuz dagitima cikti.";
            case DELIVERED -> "Siparisiniz teslim edildi.";
            case DELIVERY_FAILED -> "Kargo teslim edilemedi.";
            case RETURNING -> "Kargonuz geri donuyor.";
            case RETURNED -> "Kargonuz geri dondu.";
            default -> null;
        };
        if (message == null) return;
        String content = message + "\nKargo firmasi: " + shipment.getCarrierName();
        if (shipment.hasTrackingNumber()) content += "\nTakip numarasi: " + shipment.getTrackingNumber();
        if (shipment.getTrackingUrl() != null && !shipment.getTrackingUrl().isBlank()) content += "\nTakip: " + shipment.getTrackingUrl();
        if (shipment.getEstimatedDeliveryDate() != null && shipment.getStatus() != babyshop.enums.ShipmentStatus.DELIVERED) content += "\nTahmini teslimat: " + shipment.getEstimatedDeliveryDate();
        send(shipment.getOrder(), message, content, "SHIPMENT_STATUS_" + shipment.getId() + "_" + shipment.getStatus().name());
    }

    private void send(Order order, String subject, String content, String eventKey) {
        mailOutboxService.enqueue(order.getCustomerEmail(), "Babyshop - " + subject,
            "Merhaba,\n\nSiparis numarasi: " + order.getOrderNumber() + "\n" + content + "\n\nBabyshop", eventKey);
    }
}
