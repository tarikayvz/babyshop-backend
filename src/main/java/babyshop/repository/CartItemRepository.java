package babyshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import babyshop.entity.CartItem;
import babyshop.enums.CartItemType;

public interface CartItemRepository
        extends JpaRepository<CartItem, Long> {

    List<CartItem>
        findByCartIdOrderByCreatedAtAscIdAsc(
            Long cartId
        );

    Optional<CartItem>
        findByIdAndCartId(
            Long id,
            Long cartId
        );

    Optional<CartItem>
        findByCartIdAndItemTypeAndProductIdAndVariantIsNull(

            Long cartId,

            CartItemType itemType,

            Long productId
        );

    Optional<CartItem>
        findByCartIdAndItemTypeAndProductIdAndVariantId(

            Long cartId,

            CartItemType itemType,

            Long productId,

            Long variantId
        );

    Optional<CartItem>
        findByCartIdAndItemTypeAndGiftBoxId(

            Long cartId,

            CartItemType itemType,

            Long giftBoxId
        );

    List<CartItem>
        findByCartIdAndItemType(

            Long cartId,

            CartItemType itemType
        );

    long countByCartId(Long cartId);

    void deleteByCartId(Long cartId);
}