package babyshop.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.common.PageResponse;

import babyshop.dto.favorite.FavoriteResponse;
import babyshop.dto.favorite.FavoriteStatusResponse;
import babyshop.dto.favorite.FavoriteCountResponse;

import babyshop.entity.Favorite;
import babyshop.entity.Product;
import babyshop.entity.User;

import babyshop.enums.ProductStatus;
import babyshop.enums.UserRole;

import babyshop.exception.ApiException;

import babyshop.mapper.FavoriteMapper;

import babyshop.repository.FavoriteRepository;
import babyshop.repository.ProductRepository;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FavoriteService {

    private final FavoriteRepository favoriteRepository;

    private final ProductRepository productRepository;

    private final UserRepository userRepository;

    private final FavoriteMapper favoriteMapper;

    private User lockCustomer(Long userId) {

        User user = userRepository
            .findByIdForUpdate(userId)
            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "USER_NOT_FOUND",
                "Kullanici bulunamadi"
            ));

        validateCustomer(user);

        return user;
    }

    private void requireCustomer(Long userId) {

        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "USER_NOT_FOUND",
                "Kullanici bulunamadi"
            ));

        validateCustomer(user);
    }

    private void validateCustomer(User user) {

        if (!user.isActive()
                || user.getRole() != UserRole.CUSTOMER) {

            throw new ApiException(
                HttpStatus.FORBIDDEN,
                "CUSTOMER_ACCESS_DENIED",
                "Musteri hesabi aktif degil"
            );
        }
    }

    @Transactional
    public FavoriteResponse addFavorite(
            Long userId,
            Long productId) {

        User user = lockCustomer(userId);

        Product product = productRepository
            .findById(productId)
            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "PRODUCT_NOT_FOUND",
                "Urun bulunamadi"
            ));

        if (product.getStatus() != ProductStatus.ACTIVE) {

            throw new ApiException(
                HttpStatus.NOT_FOUND,
                "PRODUCT_NOT_AVAILABLE",
                "Urun su anda mevcut degil"
            );
        }

        Favorite existing = favoriteRepository
            .findByUserIdAndProductId(userId, productId)
            .orElse(null);

        if (existing != null) {

            return favoriteMapper.toResponse(existing);
        }

        Favorite favorite = new Favorite();

        favorite.setUser(user);
        favorite.setProduct(product);

        favorite = favoriteRepository.saveAndFlush(favorite);

        return favoriteMapper.toResponse(favorite);
    }

    @Transactional
    public void removeFavorite(
            Long userId,
            Long productId) {

        lockCustomer(userId);

        favoriteRepository.deleteByUserIdAndProductId(
            userId,
            productId
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<FavoriteResponse> getFavorites(

            Long userId,
            int page,
            int size) {

        requireCustomer(userId);

        if (page < 0 || size < 1 || size > 100) {

            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_PAGINATION",
                "Sayfalama bilgileri gecersiz"
            );
        }

        PageRequest pageable = PageRequest.of(

            page,

            size,

            Sort.by(
                Sort.Direction.DESC,
                "createdAt",
                "id"
            )
        );

        Page<Favorite> favorites =
            favoriteRepository.findByUserId(
                userId,
                pageable
            );

        return PageResponse.from(
            favorites.map(favoriteMapper::toResponse)
        );
    }

    @Transactional(readOnly = true)
    public FavoriteStatusResponse getStatus(
            Long userId,
            Long productId) {

        requireCustomer(userId);

        return new FavoriteStatusResponse(

            productId,

            favoriteRepository.existsByUserIdAndProductId(
                userId,
                productId
            ),

            favoriteRepository.countByProductId(productId)
        );
    }

    @Transactional(readOnly = true)
    public FavoriteCountResponse getCount(Long userId) {

        requireCustomer(userId);

        return new FavoriteCountResponse(
            favoriteRepository.countByUserId(userId)
        );
    }

    @Transactional(readOnly = true)
    public List<Long> getProductIds(Long userId) {

        requireCustomer(userId);

        return favoriteRepository
            .findProductIdsByUserId(userId);
    }

    @Transactional
    public void clearFavorites(Long userId) {

        lockCustomer(userId);

        favoriteRepository.deleteByUserId(userId);
    }
}