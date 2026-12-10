package babyshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import babyshop.entity.ProductVariant;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;

import babyshop.enums.ProductStatus;

public interface ProductVariantRepository
        extends JpaRepository<ProductVariant, Long> {

    List<ProductVariant> findByProductIdOrderByIdAsc(
            Long productId
    );

    List<ProductVariant>
        findByProductIdAndActiveTrueOrderByIdAsc(
            Long productId
        );

    Optional<ProductVariant> findByIdAndProductId(
            Long id,
            Long productId
    );

    Optional<ProductVariant> findBySku(String sku);

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(
            String sku,
            Long id
    );

    boolean existsByProductIdAndCombinationKey(
            Long productId,
            String combinationKey
    );

    boolean existsByProductIdAndCombinationKeyAndIdNot(
            Long productId,
            String combinationKey,
            Long id
    );

    boolean existsByOptionValues_Id(Long optionValueId);

    boolean existsByOptionValues_Option_Id(Long optionId);

    boolean existsByProductId(Long productId);

    long countByProductId(Long productId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT v
        FROM ProductVariant v
        WHERE v.id = :variantId
        AND v.product.id = :productId
        """)
    Optional<ProductVariant> findByIdAndProductIdForUpdate(

            @Param("variantId") Long variantId,

            @Param("productId") Long productId
    );
    List<ProductVariant>
    findByActiveTrueAndProduct_StatusAndStockQuantityLessThanEqualOrderByStockQuantityAscIdAsc(

        ProductStatus status,

        int threshold
    );

    @org.springframework.data.jpa.repository.Query(
        "SELECT e FROM ProductVariant e WHERE e.product.id IN :ids ORDER BY e.id"
    )
    List<ProductVariant> findForProductIds(
        @org.springframework.data.repository.query.Param("ids") List<Long> ids
    );
}