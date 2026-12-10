package babyshop.mapper;

import org.springframework.stereotype.Component;

import babyshop.dto.review.ReviewImageResponse;
import babyshop.entity.ReviewImage;

@Component
public class ReviewImageMapper {

    public ReviewImageResponse toResponse(
        ReviewImage image
    ) {

        if (image == null) {
            return null;
        }

        return new ReviewImageResponse(

            image.getId(),

            image.getImageUrl(),

            image.getAltText(),

            image.getSortOrder(),

            image.getCreatedAt()
        );
    }
}