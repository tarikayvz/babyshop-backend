package babyshop.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import babyshop.entity.CartItemComponent;

public interface CartItemComponentRepository
        extends JpaRepository<CartItemComponent, Long> {

    List<CartItemComponent>
        findByCartItemIdOrderByIdAsc(

            Long cartItemId
        );

    List<CartItemComponent>
        findByCartItemIdInOrderByIdAsc(

            List<Long> cartItemIds
        );

    long countByCartItemId(Long cartItemId);

    void deleteByCartItemId(Long cartItemId);
}