package babyshop.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import babyshop.entity.ShippingMethod;

public interface ShippingMethodRepository

        extends JpaRepository<ShippingMethod, Long>,

                JpaSpecificationExecutor<ShippingMethod> {

    Optional<ShippingMethod> findByCodeIgnoreCase(
            String code
    );

    boolean existsByCodeIgnoreCase(
            String code
    );

    boolean existsByCodeIgnoreCaseAndIdNot(
            String code,
            Long id
    );

    List<ShippingMethod>
        findAllByOrderBySortOrderAscNameAsc();

    List<ShippingMethod>
        findByCarrierIdOrderBySortOrderAscNameAsc(
            Long carrierId
        );

    Optional<ShippingMethod> findByIdAndCarrierId(

            Long id,

            Long carrierId
    );

    List<ShippingMethod>
        findByActiveTrueAndCarrier_ActiveTrueOrderBySortOrderAscNameAsc();

    List<ShippingMethod>
        findByCarrierIdAndActiveTrueOrderBySortOrderAscNameAsc(
            Long carrierId
        );

    Optional<ShippingMethod>
        findByDefaultMethodTrue();

    Optional<ShippingMethod>
        findByDefaultMethodTrueAndActiveTrueAndCarrier_ActiveTrue();

    boolean existsByCarrierId(
            Long carrierId
    );

    boolean existsByCarrierIdAndActiveTrue(
            Long carrierId
    );

    boolean existsByCarrierIdAndDefaultMethodTrue(
            Long carrierId
    );

    long countByCarrierId(
            Long carrierId
    );

    long countByActiveTrueAndCarrier_ActiveTrue();

    // ==========================================
    // AVAILABLE SHIPPING METHOD
    // ==========================================

    @Query("""
        SELECT m
        FROM ShippingMethod m
        JOIN FETCH m.carrier c
        WHERE m.id = :methodId
          AND m.active = true
          AND c.active = true
        """)
    Optional<ShippingMethod> findAvailableById(
            @Param("methodId") Long methodId
    );

    // ==========================================
    // PESSIMISTIC LOCK
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT m
        FROM ShippingMethod m
        WHERE m.id = :methodId
        """)
    Optional<ShippingMethod> findByIdForUpdate(
            @Param("methodId") Long methodId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT m
        FROM ShippingMethod m
        WHERE m.defaultMethod = true
        """)
    Optional<ShippingMethod> findDefaultForUpdate();
}