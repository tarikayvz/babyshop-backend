package babyshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import babyshop.entity.OrderItem;
import babyshop.enums.CartItemType;

@Repository
public interface OrderItemRepository
        extends JpaRepository<OrderItem, Long> {

    List<OrderItem> findByOrderIdOrderByIdAsc(

            Long orderId
    );

    Optional<OrderItem> findByIdAndOrderId(

            Long id,

            Long orderId
    );

    List<OrderItem> findByOrderIdAndItemTypeOrderByIdAsc(

            Long orderId,

            CartItemType itemType
    );

    long countByOrderId(Long orderId);

    boolean existsByProductId(Long productId);

    boolean existsByVariantId(Long variantId);

    boolean existsByGiftBoxId(Long giftBoxId);
}