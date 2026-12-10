package babyshop.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import babyshop.entity.StockMovement;

import babyshop.enums.StockMovementType;
import babyshop.enums.StockReferenceType;

public interface StockMovementRepository
        extends JpaRepository<StockMovement, Long>,
                JpaSpecificationExecutor<StockMovement> {

    // ==========================================
    // PRODUCT MOVEMENTS
    // ==========================================

    Page<StockMovement> findByProductId(
            Long productId,
            Pageable pageable
    );

    // ==========================================
    // VARIANT MOVEMENTS
    // ==========================================

    Page<StockMovement> findByProductIdAndVariantId(
            Long productId,
            Long variantId,
            Pageable pageable
    );

    // ==========================================
    // MOVEMENT TYPE
    // ==========================================

    Page<StockMovement> findByMovementType(
            StockMovementType movementType,
            Pageable pageable
    );

    // ==========================================
    // REFERENCE
    // ==========================================

    Page<StockMovement>
        findByReferenceTypeAndReferenceId(

            StockReferenceType referenceType,

            Long referenceId,

            Pageable pageable
        );

    // ==========================================
    // USER MOVEMENTS
    // ==========================================

    Page<StockMovement> findByPerformedById(
            Long userId,
            Pageable pageable
    );
}