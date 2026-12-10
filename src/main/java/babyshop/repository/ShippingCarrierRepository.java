package babyshop.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import babyshop.entity.ShippingCarrier;

public interface ShippingCarrierRepository

        extends JpaRepository<ShippingCarrier, Long>,

                JpaSpecificationExecutor<ShippingCarrier> {

    Optional<ShippingCarrier> findByCodeIgnoreCase(
            String code
    );

    boolean existsByCodeIgnoreCase(
            String code
    );

    boolean existsByCodeIgnoreCaseAndIdNot(
            String code,
            Long id
    );

    List<ShippingCarrier>
        findAllByOrderBySortOrderAscNameAsc();

    List<ShippingCarrier>
        findByActiveTrueOrderBySortOrderAscNameAsc();

    long countByActiveTrue();

    // ==========================================
    // PESSIMISTIC LOCK
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT c
        FROM ShippingCarrier c
        WHERE c.id = :carrierId
        """)
    Optional<ShippingCarrier> findByIdForUpdate(
            @Param("carrierId") Long carrierId
    );
}