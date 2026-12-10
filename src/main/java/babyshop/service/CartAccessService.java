package babyshop.service;

import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.Cart;
import babyshop.entity.CartItem;
import babyshop.entity.User;

import babyshop.enums.UserRole;

import babyshop.exception.ApiException;

import babyshop.repository.CartRepository;
import babyshop.repository.CartItemRepository;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CartAccessService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final int MAX_CART_ITEMS = 100;

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final CartRepository cartRepository;

    private final CartItemRepository cartItemRepository;

    private final UserRepository userRepository;

    // ==========================================
    // GET OR CREATE LOCKED CART
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public Cart getOrCreateLockedCart(Long userId) {

        User user = userRepository

                .findByIdForUpdate(userId)

                .orElseThrow(this::userNotFound);

        validateCustomer(user);

        return cartRepository

                .findByUserIdForUpdate(userId)

                .orElseGet(() -> createCart(user));
    }

    // ==========================================
    // CREATE CART
    // ==========================================

    private Cart createCart(User user) {

        Cart cart = new Cart();

        cart.setUser(user);

        return cartRepository.saveAndFlush(cart);
    }

    // ==========================================
    // FIND OWNED CART ITEM
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public CartItem findCartItem(

            Cart cart,

            Long cartItemId) {

        return cartItemRepository

                .findByIdAndCartId(

                    cartItemId,

                    cart.getId()
                )

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "CART_ITEM_NOT_FOUND",

                    "Sepet kalemi bulunamadı."
                ));
    }

    // ==========================================
    // VALIDATE CART CAPACITY
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public void validateCartCapacity(Cart cart) {

        long itemCount = cartItemRepository

                .countByCartId(cart.getId());

        if (itemCount >= MAX_CART_ITEMS) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "CART_ITEM_LIMIT_EXCEEDED",

                "Sepete en fazla 100 farklı satış kalemi eklenebilir."
            );
        }
    }

    // ==========================================
    // UPDATE CART TIMESTAMP
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public void touchCart(Cart cart) {

        cart.setUpdatedAt(Instant.now());

        cartRepository.save(cart);
    }

    // ==========================================
    // VALIDATE CUSTOMER
    // ==========================================

    private void validateCustomer(User user) {

        if (!user.isActive()) {

            throw new ApiException(

                HttpStatus.FORBIDDEN,

                "ACCOUNT_DISABLED",

                "Kullanıcı hesabı aktif değil."
            );
        }

        if (user.getRole() != UserRole.CUSTOMER) {

            throw new ApiException(

                HttpStatus.FORBIDDEN,

                "CUSTOMER_ROLE_REQUIRED",

                "Bu işlem yalnızca müşteriler tarafından yapılabilir."
            );
        }
    }

    // ==========================================
    // EXCEPTIONS
    // ==========================================

    private ApiException userNotFound() {

        return new ApiException(

            HttpStatus.NOT_FOUND,

            "USER_NOT_FOUND",

            "Kullanıcı bulunamadı."
        );
    }
}