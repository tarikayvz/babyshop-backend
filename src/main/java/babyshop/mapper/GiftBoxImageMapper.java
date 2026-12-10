package babyshop.mapper;

import org.springframework.stereotype.Component;

import babyshop.dto.giftbox.GiftBoxImageResponse;

import babyshop.entity.GiftBoxImage;

@Component
public class GiftBoxImageMapper {

    public GiftBoxImageResponse toResponse(
            GiftBoxImage image) {

        return new GiftBoxImageResponse(

                image.getId(),

                image.getGiftBox().getId(),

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