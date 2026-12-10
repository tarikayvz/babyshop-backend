package babyshop.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import babyshop.entity.OrderItemComponent;

@Repository
public interface OrderItemComponentRepository
        extends JpaRepository<OrderItemComponent, Long> {

    List<OrderItemComponent>
        findByOrderItemIdOrderByIdAsc(

            Long orderItemId
        );

    List<OrderItemComponent>
        findByOrderItemIdInOrderByIdAsc(

            List<Long> orderItemIds
        );

    List<OrderItemComponent>
        findByOrderItem_Order_IdOrderByIdAsc(

            Long orderId
        );

    long countByOrderItemId(Long orderItemId);

    boolean existsByProductId(Long productId);

    boolean existsByVariantId(Long variantId);
}