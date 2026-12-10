package babyshop.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import babyshop.dto.customgiftbox.*;

import babyshop.entity.CustomGiftBoxSettings;
import babyshop.entity.CustomGiftBoxDiscountTier;

@Component
public class CustomGiftBoxMapper {

    // ==========================================
    // MAP DISCOUNT TIER
    // ==========================================

    public CustomGiftBoxDiscountTierResponse toTierResponse(

            CustomGiftBoxDiscountTier tier) {

        return new CustomGiftBoxDiscountTierResponse(

                tier.getId(),

                tier.getName(),

                tier.getMinQuantity(),

                tier.getDiscountPercentage(),

                tier.isActive(),

                tier.getCreatedAt(),

                tier.getUpdatedAt()
        );
    }

    // ==========================================
    // MAP SETTINGS
    // ==========================================

    public CustomGiftBoxSettingsResponse toSettingsResponse(

            CustomGiftBoxSettings settings,

            List<CustomGiftBoxDiscountTier> tiers) {

        List<CustomGiftBoxDiscountTierResponse> tierResponses =

                tiers.stream()

                    .map(this::toTierResponse)

                    .toList();

        return new CustomGiftBoxSettingsResponse(

                settings.getId(),

                settings.isEnabled(),

                settings.getMinItems(),

                settings.getMaxItems(),

                settings.getPackagingFee(),

                settings.getPreparationDays(),

                settings.isAllowDiscountedProducts(),

                tierResponses,

                settings.getCreatedAt(),

                settings.getUpdatedAt()
        );
    }
}