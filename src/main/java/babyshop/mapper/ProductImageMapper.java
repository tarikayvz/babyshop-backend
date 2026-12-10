package babyshop.mapper;

import org.springframework.stereotype.Component;

import babyshop.dto.image.ProductImageResponse;
import babyshop.entity.ProductImage;

@Component
public class ProductImageMapper {

    public ProductImageResponse toResponse(
            ProductImage image) {

        return new ProductImageResponse(

                image.getId(),
                image.getProduct().getId(),
                image.getImageUrl(),
                image.getAltText(),
                image.getContentType(),
                image.getFileSize(),
                image.isPrimaryImage(),
                image.getSortOrder(),
                image.getCreatedAt()
        );
    }
}