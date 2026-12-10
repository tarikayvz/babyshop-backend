package babyshop.service;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.Order;
import babyshop.entity.Promotion;
import babyshop.entity.PromotionUsage;

import babyshop.enums.PromotionUsageStatus;
import babyshop.enums.OrderStatus;
import babyshop.enums.PaymentStatus;

import babyshop.dto.promotion.AppliedPromotionResponse;

import babyshop.repository.PromotionRepository;
import babyshop.repository.PromotionUsageRepository;

import babyshop.exception.ApiException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PromotionUsageService {

    private final PromotionRepository promotionRepository;

    private final PromotionUsageRepository usageRepository;

    private static final List<PromotionUsageStatus>
        COUNTED_STATUSES = List.of(

            PromotionUsageStatus.RESERVED,

            PromotionUsageStatus.CONSUMED
        );

    // ==========================================
    // RESERVE PROMOTION
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public void reserve(

        Order order,

        AppliedPromotionResponse applied
    ) {

        if (applied == null) {
            return;
        }

        if (
            order.getStatus() != OrderStatus.PENDING_PAYMENT
            || order.getPaymentStatus() != PaymentStatus.PENDING
        ) {

            throw conflict(
                "PROMOTION_RESERVATION_NOT_ALLOWED",
                "Siparis kampanya rezervasyonuna uygun degil."
            );
        }

        Promotion promotion = promotionRepository
            .findByIdForUpdate(applied.promotionId())
            .orElseThrow(() -> conflict(

                "PROMOTION_NOT_FOUND",

                "Kampanya bulunamadi."
            ));

        PromotionUsage existing = usageRepository
            .findByOrderIdForUpdate(order.getId())
            .orElse(null);

        if (existing != null) {

            if (
                existing.isReserved()
                && existing.getPromotion().getId()
                    .equals(applied.promotionId())
                && existing.getDiscountAmount()
                    .compareTo(applied.discountAmount()) == 0
            ) {
                return;
            }

            throw conflict(
                "PROMOTION_USAGE_ALREADY_EXISTS",
                "Siparis icin kampanya kaydi mevcut."
            );
        }

        Instant now = Instant.now();

        if (!promotion.isAvailable(now)) {

            throw conflict(
                "PROMOTION_UNAVAILABLE",
                "Kampanya artik kullanilabilir degil."
            );
        }

        if (
            applied.discountAmount().signum() <= 0
            || applied.eligibleAmount().signum() <= 0
            || applied.discountAmount()
                .compareTo(applied.eligibleAmount()) > 0
            || order.getPromotionDiscountAmount()
                .compareTo(applied.discountAmount()) != 0
        ) {

            throw new IllegalStateException(
                "Kampanya indirim tutari tutarsiz."
            );
        }

        validateUsageLimits(

            promotion,

            order.getUser().getId()
        );

        PromotionUsage usage = new PromotionUsage();

        usage.setPromotion(promotion);

        usage.setUser(order.getUser());

        usage.setOrder(order);

        usage.setPromotionName(applied.promotionName());

        usage.setPromotionCode(applied.code());

        usage.setDiscountAmount(
            applied.discountAmount()
        );

        usage.setEligibleAmount(
            applied.eligibleAmount()
        );

        usage.setStatus(
            PromotionUsageStatus.RESERVED
        );

        usage.setReservedAt(now);

        usageRepository.saveAndFlush(usage);
    }

    // ==========================================
    // CONSUME PROMOTION
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public void consume(Order order) {

        PromotionUsage usage = usageRepository
            .findByOrderIdForUpdate(order.getId())
            .orElse(null);

        if (usage == null) {

            if (
                order.getPromotionDiscountAmount()
                    .signum() > 0
            ) {

                throw new IllegalStateException(
                    "Kampanya rezervasyonu bulunamadi."
                );
            }

            return;
        }

        if (usage.isConsumed()) {
            return;
        }

        if (
            !usage.isReserved()
            || order.getPaymentStatus() != PaymentStatus.PAID
            || order.getStatus() != OrderStatus.CONFIRMED
        ) {

            throw conflict(
                "PROMOTION_CONSUMPTION_NOT_ALLOWED",
                "Kampanya kullanimi kesinlestirilemedi."
            );
        }

        usage.setStatus(
            PromotionUsageStatus.CONSUMED
        );

        usage.setConsumedAt(Instant.now());

        usageRepository.save(usage);
    }

    // ==========================================
    // RELEASE PROMOTION
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public void release(

        Order order,

        String reason
    ) {

        PromotionUsage usage = usageRepository
            .findByOrderIdForUpdate(order.getId())
            .orElse(null);

        if (usage == null) {

            if (
                order.getPromotionDiscountAmount()
                    .signum() > 0
            ) {

                throw new IllegalStateException(
                    "Kampanya rezervasyonu bulunamadi."
                );
            }

            return;
        }

        if (usage.isReleased()) {
            return;
        }

        if (
            !usage.isReserved()
            || (
                order.getStatus() != OrderStatus.CANCELLED
                && order.getStatus() != OrderStatus.EXPIRED
            )
            || (
                order.getPaymentStatus() != PaymentStatus.PENDING
                && order.getPaymentStatus() != PaymentStatus.FAILED
            )
        ) {

            throw conflict(
                "PROMOTION_RELEASE_NOT_ALLOWED",
                "Kampanya rezervasyonu kaldirilamaz."
            );
        }

        usage.setStatus(
            PromotionUsageStatus.RELEASED
        );

        usage.setReleasedAt(Instant.now());

        usage.setReleaseReason(reason);

        usageRepository.save(usage);
    }

    // ==========================================
    // VALIDATE USAGE LIMITS
    // ==========================================

    private void validateUsageLimits(

        Promotion promotion,

        Long userId
    ) {

        if (promotion.getTotalUsageLimit() != null) {

            long totalUsage = usageRepository
                .countByPromotionIdAndStatusIn(

                    promotion.getId(),

                    COUNTED_STATUSES
                );

            if (
                totalUsage >= promotion.getTotalUsageLimit()
            ) {

                throw conflict(

                    "PROMOTION_USAGE_LIMIT_REACHED",

                    "Kampanya kullanim limiti doldu."
                );
            }
        }

        if (
            promotion.getPerCustomerUsageLimit() != null
        ) {

            long customerUsage = usageRepository
                .countByPromotionIdAndUserIdAndStatusIn(

                    promotion.getId(),

                    userId,

                    COUNTED_STATUSES
                );

            if (
                customerUsage
                    >= promotion.getPerCustomerUsageLimit()
            ) {

                throw conflict(

                    "CUSTOMER_PROMOTION_LIMIT_REACHED",

                    "Kampanya kullanim hakkiniz doldu."
                );
            }
        }
    }

    private ApiException conflict(

        String code,

        String message
    ) {

        return new ApiException(

            HttpStatus.CONFLICT,

            code,

            message
        );
    }
}