package babyshop.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.customgiftbox.*;

import babyshop.entity.CustomGiftBoxSettings;
import babyshop.entity.CustomGiftBoxDiscountTier;

import babyshop.exception.ApiException;

import babyshop.mapper.CustomGiftBoxMapper;

import babyshop.repository.CustomGiftBoxSettingsRepository;
import babyshop.repository.CustomGiftBoxDiscountTierRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CustomGiftBoxAdminService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final Long SETTINGS_ID = 1L;

    private static final int MAX_DISCOUNT_TIERS = 100;

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final CustomGiftBoxSettingsRepository
            settingsRepository;

    private final CustomGiftBoxDiscountTierRepository
            tierRepository;

    private final CustomGiftBoxMapper mapper;

    // ==========================================
    // GET SETTINGS
    // ==========================================

    @Transactional(readOnly = true)
    public CustomGiftBoxSettingsResponse getSettings() {

        CustomGiftBoxSettings settings =
                findSettings();

        return mapSettings(settings);
    }

    // ==========================================
    // UPDATE SETTINGS
    // ==========================================

    @Transactional
    public CustomGiftBoxSettingsResponse updateSettings(

            CustomGiftBoxSettingsRequest request) {

        CustomGiftBoxSettings settings =
                lockSettings();

        if (request.minItems() > request.maxItems()) {

            throw badRequest(

                "INVALID_ITEM_RANGE",

                "Minimum ürün adedi maksimum adetten büyük olamaz."
            );
        }

        List<CustomGiftBoxDiscountTier> tiers =

                tierRepository
                    .findBySettingsIdOrderByMinQuantityAsc(
                        SETTINGS_ID
                    );

        validateActiveTiers(

                tiers,

                request.minItems(),

                request.maxItems()
        );

        settings.setEnabled(request.enabled());

        settings.setMinItems(request.minItems());

        settings.setMaxItems(request.maxItems());

        settings.setPackagingFee(
            request.packagingFee()
        );

        settings.setPreparationDays(
            request.preparationDays()
        );

        settings.setAllowDiscountedProducts(
            request.allowDiscountedProducts()
        );

        CustomGiftBoxSettings savedSettings =

                settingsRepository.saveAndFlush(settings);

        return mapper.toSettingsResponse(

                savedSettings,

                tiers
        );
    }

    // ==========================================
    // GET DISCOUNT TIERS
    // ==========================================

    @Transactional(readOnly = true)
    public List<CustomGiftBoxDiscountTierResponse> getTiers() {

        findSettings();

        return tierRepository

                .findBySettingsIdOrderByMinQuantityAsc(
                    SETTINGS_ID
                )

                .stream()

                .map(mapper::toTierResponse)

                .toList();
    }

    // ==========================================
    // GET DISCOUNT TIER
    // ==========================================

    @Transactional(readOnly = true)
    public CustomGiftBoxDiscountTierResponse getTier(

            Long tierId) {

        return mapper.toTierResponse(

                findTier(tierId)
        );
    }

    // ==========================================
    // CREATE DISCOUNT TIER
    // ==========================================

    @Transactional
    public CustomGiftBoxDiscountTierResponse createTier(

            CustomGiftBoxDiscountTierRequest request) {

        CustomGiftBoxSettings settings =
                lockSettings();

        if (tierRepository.countBySettingsId(SETTINGS_ID)
                >= MAX_DISCOUNT_TIERS) {

            throw badRequest(

                "DISCOUNT_TIER_LIMIT_EXCEEDED",

                "Maksimum indirim seviyesi sayısına ulaşıldı."
            );
        }

        if (tierRepository.existsBySettingsIdAndMinQuantity(

                SETTINGS_ID,

                request.minQuantity())) {

            throw duplicateQuantity();
        }

        CustomGiftBoxDiscountTier tier =
                new CustomGiftBoxDiscountTier();

        tier.setSettings(settings);

        tier.setActive(true);

        applyTierRequest(tier, request);

        List<CustomGiftBoxDiscountTier> tiers =

                new ArrayList<>(

                    tierRepository
                        .findBySettingsIdOrderByMinQuantityAsc(
                            SETTINGS_ID
                        )
                );

        tiers.add(tier);

        validateActiveTiers(

                tiers,

                settings.getMinItems(),

                settings.getMaxItems()
        );

        return mapper.toTierResponse(

                tierRepository.saveAndFlush(tier)
        );
    }

    // ==========================================
    // UPDATE DISCOUNT TIER
    // ==========================================

    @Transactional
    public CustomGiftBoxDiscountTierResponse updateTier(

            Long tierId,

            CustomGiftBoxDiscountTierRequest request) {

        CustomGiftBoxSettings settings =
                lockSettings();

        CustomGiftBoxDiscountTier tier =
                findTier(tierId);

        if (tierRepository
                .existsBySettingsIdAndMinQuantityAndIdNot(

                    SETTINGS_ID,

                    request.minQuantity(),

                    tierId
                )) {

            throw duplicateQuantity();
        }

        List<CustomGiftBoxDiscountTier> tiers =

                tierRepository
                    .findBySettingsIdOrderByMinQuantityAsc(
                        SETTINGS_ID
                    );

        applyTierRequest(tier, request);

        validateActiveTiers(

                tiers,

                settings.getMinItems(),

                settings.getMaxItems()
        );

        return mapper.toTierResponse(

                tierRepository.saveAndFlush(tier)
        );
    }

    // ==========================================
    // CHANGE TIER STATUS
    // ==========================================

    @Transactional
    public CustomGiftBoxDiscountTierResponse changeTierStatus(

            Long tierId,

            boolean active) {

        CustomGiftBoxSettings settings =
                lockSettings();

        CustomGiftBoxDiscountTier tier =
                findTier(tierId);

        List<CustomGiftBoxDiscountTier> tiers =

                tierRepository
                    .findBySettingsIdOrderByMinQuantityAsc(
                        SETTINGS_ID
                    );

        tier.setActive(active);

        validateActiveTiers(

                tiers,

                settings.getMinItems(),

                settings.getMaxItems()
        );

        return mapper.toTierResponse(

                tierRepository.saveAndFlush(tier)
        );
    }

    // ==========================================
    // DELETE DISCOUNT TIER
    // ==========================================

    @Transactional
    public void deleteTier(Long tierId) {

        lockSettings();

        CustomGiftBoxDiscountTier tier =
                findTier(tierId);

        tierRepository.delete(tier);

        tierRepository.flush();
    }

    // ==========================================
    // APPLY TIER REQUEST
    // ==========================================

    private void applyTierRequest(

            CustomGiftBoxDiscountTier tier,

            CustomGiftBoxDiscountTierRequest request) {

        tier.setName(request.name().trim());

        tier.setMinQuantity(request.minQuantity());

        tier.setDiscountPercentage(
            request.discountPercentage()
        );
    }

    // ==========================================
    // VALIDATE ACTIVE DISCOUNT TIERS
    // ==========================================

    private void validateActiveTiers(

            List<CustomGiftBoxDiscountTier> tiers,

            int minItems,

            int maxItems) {

        List<CustomGiftBoxDiscountTier> activeTiers =

                tiers.stream()

                    .filter(
                        CustomGiftBoxDiscountTier::isActive
                    )

                    .sorted(

                        Comparator.comparingInt(
                            CustomGiftBoxDiscountTier::getMinQuantity
                        )
                    )

                    .toList();

        BigDecimal previousDiscount = BigDecimal.ZERO;

        int previousQuantity = 0;

        for (CustomGiftBoxDiscountTier tier : activeTiers) {

            int quantity = tier.getMinQuantity();

            BigDecimal discount =
                    tier.getDiscountPercentage();

            // Minimum ve maksimum adet kontrolü

            if (quantity < minItems

                    || quantity > maxItems) {

                throw badRequest(

                    "DISCOUNT_TIER_OUT_OF_RANGE",

                    "Aktif indirim seviyeleri minimum ve maksimum "
                    + "ürün adedi sınırları içerisinde olmalıdır."
                );
            }

            // Aynı minimum adet kontrolü

            if (quantity == previousQuantity) {

                throw duplicateQuantity();
            }

            // İndirim oranları artan sırada olmalı

            if (discount.compareTo(previousDiscount) <= 0) {

                throw badRequest(

                    "INVALID_DISCOUNT_ORDER",

                    "Ürün adedi arttıkça indirim oranı da artmalıdır."
                );
            }

            previousQuantity = quantity;

            previousDiscount = discount;
        }
    }

    // ==========================================
    // MAP SETTINGS
    // ==========================================

    private CustomGiftBoxSettingsResponse mapSettings(

            CustomGiftBoxSettings settings) {

        List<CustomGiftBoxDiscountTier> tiers =

                tierRepository
                    .findBySettingsIdOrderByMinQuantityAsc(
                        SETTINGS_ID
                    );

        return mapper.toSettingsResponse(

                settings,

                tiers
        );
    }

    // ==========================================
    // FIND SETTINGS
    // ==========================================

    private CustomGiftBoxSettings findSettings() {

        return settingsRepository

                .findById(SETTINGS_ID)

                .orElseThrow(this::settingsNotFound);
    }

    // ==========================================
    // LOCK SETTINGS
    // ==========================================

    private CustomGiftBoxSettings lockSettings() {

        return settingsRepository

                .findByIdForUpdate(SETTINGS_ID)

                .orElseThrow(this::settingsNotFound);
    }

    // ==========================================
    // FIND TIER
    // ==========================================

    private CustomGiftBoxDiscountTier findTier(

            Long tierId) {

        return tierRepository

                .findByIdAndSettingsId(

                    tierId,

                    SETTINGS_ID
                )

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "DISCOUNT_TIER_NOT_FOUND",

                    "İndirim seviyesi bulunamadı."
                ));
    }

    // ==========================================
    // EXCEPTIONS
    // ==========================================

    private ApiException settingsNotFound() {

        return new ApiException(

                HttpStatus.INTERNAL_SERVER_ERROR,

                "CUSTOM_GIFT_BOX_SETTINGS_NOT_FOUND",

                "Hediye kutusu sistem ayarları bulunamadı."
        );
    }

    private ApiException duplicateQuantity() {

        return new ApiException(

                HttpStatus.CONFLICT,

                "DISCOUNT_TIER_ALREADY_EXISTS",

                "Bu minimum ürün adedi için zaten bir indirim seviyesi var."
        );
    }

    private ApiException badRequest(

            String code,

            String message) {

        return new ApiException(

                HttpStatus.BAD_REQUEST,

                code,

                message
        );
    }
}