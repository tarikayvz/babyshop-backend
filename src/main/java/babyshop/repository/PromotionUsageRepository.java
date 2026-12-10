package babyshop.repository;

import java.math.BigDecimal;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;

import babyshop.entity.PromotionUsage;

import babyshop.enums.PromotionUsageStatus;

public interface PromotionUsageRepository
    extends JpaRepository<PromotionUsage, Long> {

    Optional<PromotionUsage> findByOrderId(Long orderId);

    boolean existsByOrderId(Long orderId);

    Page<PromotionUsage> findByPromotionId(
        Long promotionId,
        Pageable pageable
    );

    Page<PromotionUsage> findByUserId(
        Long userId,
        Pageable pageable
    );

    Page<PromotionUsage> findByPromotionIdAndStatus(
        Long promotionId,
        PromotionUsageStatus status,
        Pageable pageable
    );

    long countByPromotionId(Long promotionId);

    long countByStatus(PromotionUsageStatus status);

    long countByPromotionIdAndStatus(
        Long promotionId,
        PromotionUsageStatus status
    );

    long countByPromotionIdAndStatusIn(
        Long promotionId,
        Collection<PromotionUsageStatus> statuses
    );

    long countByPromotionIdAndUserIdAndStatusIn(
        Long promotionId,
        Long userId,
        Collection<PromotionUsageStatus> statuses
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT pu
        FROM PromotionUsage pu
        WHERE pu.order.id = :orderId
        """)
    Optional<PromotionUsage> findByOrderIdForUpdate(
        @Param("orderId") Long orderId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT pu
        FROM PromotionUsage pu
        WHERE pu.id = :id
        """)
    Optional<PromotionUsage> findByIdForUpdate(
        @Param("id") Long id
    );

    @Query("""
        SELECT COALESCE(SUM(pu.discountAmount), 0)
        FROM PromotionUsage pu
        WHERE pu.promotion.id = :promotionId
          AND pu.status = :status
        """)
    BigDecimal sumDiscountByPromotionIdAndStatus(
        @Param("promotionId") Long promotionId,
        @Param("status") PromotionUsageStatus status
    );

    @Query("""
        SELECT COALESCE(SUM(pu.discountAmount), 0)
        FROM PromotionUsage pu
        WHERE pu.status = :status
        """)
    BigDecimal sumDiscountByStatus(
        @Param("status") PromotionUsageStatus status
    );

    @Query("""
        SELECT pu.status, COUNT(pu.id)
        FROM PromotionUsage pu
        GROUP BY pu.status
        """)
    List<Object[]> countGroupedByStatus();
}