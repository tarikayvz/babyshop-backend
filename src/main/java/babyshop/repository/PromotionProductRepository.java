package babyshop.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;

import babyshop.entity.PromotionProduct;

public interface PromotionProductRepository
    extends JpaRepository<PromotionProduct, Long> {

    List<PromotionProduct> findByPromotionIdOrderByIdAsc(
        Long promotionId
    );

    boolean existsByPromotionIdAndProductId(
        Long promotionId,
        Long productId
    );

    long countByPromotionId(Long promotionId);

    void deleteByPromotionId(Long promotionId);

    @Query("""
        SELECT pp.product.id
        FROM PromotionProduct pp
        WHERE pp.promotion.id = :promotionId
        ORDER BY pp.product.id
        """)
    List<Long> findProductIds(
        @Param("promotionId") Long promotionId
    );
}