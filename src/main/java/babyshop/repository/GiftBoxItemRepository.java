package babyshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import babyshop.entity.GiftBoxItem;

public interface GiftBoxItemRepository

        extends JpaRepository<GiftBoxItem, Long> {

    // ==========================================
    // LIST ITEMS
    // ==========================================

    List<GiftBoxItem>
        findByGiftBoxIdOrderBySortOrderAscIdAsc(

            Long giftBoxId
        );

    // ==========================================
    // FIND ITEM
    // ==========================================

    Optional<GiftBoxItem> findByIdAndGiftBoxId(

            Long id,

            Long giftBoxId
    );

    // ==========================================
    // SIMPLE PRODUCT CHECK
    // ==========================================

    boolean existsByGiftBoxIdAndProductIdAndVariantIsNull(

            Long giftBoxId,

            Long productId
    );

    // ==========================================
    // VARIANT CHECK
    // ==========================================

    boolean existsByGiftBoxIdAndVariantId(

            Long giftBoxId,

            Long variantId
    );

    // ==========================================
    // COUNT
    // ==========================================

    long countByGiftBoxId(Long giftBoxId);

    // ==========================================
    // PRODUCT USAGE
    // ==========================================

    boolean existsByProductId(Long productId);

    boolean existsByVariantId(Long variantId);

    List<GiftBoxItem> findByProductId(

            Long productId
    );

    List<GiftBoxItem> findByVariantId(

            Long variantId
    );

    @org.springframework.data.jpa.repository.Query(
        "SELECT e FROM GiftBoxItem e WHERE e.giftBox.id IN :ids ORDER BY e.sortOrder, e.id"
    )
    List<GiftBoxItem> findForGiftBoxIds(
        @org.springframework.data.repository.query.Param("ids") List<Long> ids
    );
}