package babyshop.repository;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import org.springframework.data.jpa.repository.Lock;

import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;

import babyshop.entity.GiftBox;

public interface GiftBoxRepository

        extends JpaRepository<GiftBox, Long>,

                JpaSpecificationExecutor<GiftBox> {

    // ==========================================
    // SLUG
    // ==========================================

    Optional<GiftBox> findBySlug(String slug);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(

            String slug,

            Long id
    );

    // ==========================================
    // SKU
    // ==========================================

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(

            String sku,

            Long id
    );

    // ==========================================
    // LOCK
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT g
        FROM GiftBox g
        WHERE g.id = :id
        """)
    Optional<GiftBox> findByIdForUpdate(

            @Param("id") Long id
    );
}