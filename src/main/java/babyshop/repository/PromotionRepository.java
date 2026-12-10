package babyshop.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;

import babyshop.entity.Promotion;

import babyshop.enums.PromotionStatus;
import babyshop.enums.PromotionType;

public interface PromotionRepository extends
    JpaRepository<Promotion, Long>,
    JpaSpecificationExecutor<Promotion> {

    Optional<Promotion> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(
        String code,
        Long id
    );

    Page<Promotion> findByStatus(
        PromotionStatus status,
        Pageable pageable
    );

    Page<Promotion> findByPromotionType(
        PromotionType promotionType,
        Pageable pageable
    );

    Page<Promotion> findByStatusAndPromotionType(
        PromotionStatus status,
        PromotionType promotionType,
        Pageable pageable
    );

    long countByStatus(PromotionStatus status);

    long countByPromotionType(PromotionType promotionType);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT p
        FROM Promotion p
        WHERE p.id = :id
        """)
    Optional<Promotion> findByIdForUpdate(
        @Param("id") Long id
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT p
        FROM Promotion p
        WHERE UPPER(p.code) = UPPER(:code)
        """)
    Optional<Promotion> findByCodeForUpdate(
        @Param("code") String code
    );

    @Query("""
        SELECT p
        FROM Promotion p
        WHERE p.promotionType = :type
          AND p.status = :status
          AND p.startsAt <= :now
          AND (
              p.endsAt IS NULL
              OR p.endsAt > :now
          )
        ORDER BY p.priority DESC, p.id ASC
        """)
    List<Promotion> findAvailablePromotions(
        @Param("type") PromotionType type,
        @Param("status") PromotionStatus status,
        @Param("now") Instant now
    );

    @Query("""
        SELECT p.status, COUNT(p.id)
        FROM Promotion p
        GROUP BY p.status
        """)
    List<Object[]> countGroupedByStatus();
}