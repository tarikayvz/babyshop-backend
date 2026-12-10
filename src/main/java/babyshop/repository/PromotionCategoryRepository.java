package babyshop.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;

import babyshop.entity.PromotionCategory;

public interface PromotionCategoryRepository
    extends JpaRepository<PromotionCategory, Long> {

    List<PromotionCategory> findByPromotionIdOrderByIdAsc(
        Long promotionId
    );

    boolean existsByPromotionIdAndCategoryId(
        Long promotionId,
        Long categoryId
    );

    long countByPromotionId(Long promotionId);

    void deleteByPromotionId(Long promotionId);

    @Query("""
        SELECT pc.category.id
        FROM PromotionCategory pc
        WHERE pc.promotion.id = :promotionId
        ORDER BY pc.category.id
        """)
    List<Long> findCategoryIds(
        @Param("promotionId") Long promotionId
    );
}