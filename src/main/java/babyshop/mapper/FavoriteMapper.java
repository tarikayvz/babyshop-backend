package babyshop.mapper;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;

import babyshop.dto.favorite.FavoriteResponse;

import babyshop.entity.Favorite;
import babyshop.entity.Product;

import babyshop.enums.ProductStatus;

@Component
public class FavoriteMapper {

    public FavoriteResponse toResponse(Favorite favorite) {

        Product product = favorite.getProduct();

        BigDecimal effectivePrice =
            product.getSalePrice() != null
                ? product.getSalePrice()
                : product.getPrice();

        boolean available =
            product.getStatus() == ProductStatus.ACTIVE
                && !product.isHasVariants()
                && product.getStockQuantity() > 0;

        return new FavoriteResponse(

            favorite.getId(),

            product.getId(),

            product.getName(),

            product.getSlug(),

            product.getSku(),

            product.getPrice(),

            product.getSalePrice(),

            effectivePrice,

            product.getStockQuantity(),

            product.isHasVariants(),

            product.getStatus(),

            available,

            favorite.getCreatedAt()
        );
    }
}