package babyshop.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.HashSet;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import babyshop.dto.promotion.PromotionRequest;

import babyshop.enums.DiscountType;
import babyshop.enums.PromotionType;
import babyshop.enums.PromotionScope;

import babyshop.exception.ApiException;

import babyshop.repository.PromotionRepository;
import babyshop.repository.ProductRepository;
import babyshop.repository.CategoryRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PromotionValidationService {

    private final PromotionRepository promotionRepository;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public String validate(
        PromotionRequest request,
        Long existingId
    ) {

        String code = normalizeCode(request.code());

        if (request.promotionType() == PromotionType.COUPON) {

            if (code == null || !code.matches("[A-Z0-9_-]{3,50}")) {
                throw invalid("INVALID_COUPON_CODE",
                    "Gecersiz kupon kodu.");
            }

            boolean exists = existingId == null
                ? promotionRepository.existsByCodeIgnoreCase(code)
                : promotionRepository.existsByCodeIgnoreCaseAndIdNot(
                    code, existingId
                );

            if (exists) {
                throw new ApiException(
                    HttpStatus.CONFLICT,
                    "COUPON_CODE_ALREADY_EXISTS",
                    "Kupon kodu zaten kullaniliyor."
                );
            }

        } else if (code != null) {

            throw invalid(
                "AUTOMATIC_PROMOTION_CODE",
                "Otomatik kampanyada kupon kodu olamaz."
            );
        }

        if (request.discountValue().signum() <= 0) {
            throw invalid("INVALID_DISCOUNT", "Indirim pozitif olmali.");
        }

        if (
            request.discountType() == DiscountType.PERCENTAGE
            && request.discountValue().compareTo(
                BigDecimal.valueOf(100)
            ) > 0
        ) {
            throw invalid(
                "INVALID_PERCENTAGE",
                "Yuzdelik indirim 100'u asamaz."
            );
        }

        if (
            request.endsAt() != null
            && !request.endsAt().isAfter(request.startsAt())
        ) {
            throw invalid(
                "INVALID_PROMOTION_DATES",
                "Bitis tarihi baslangictan sonra olmali."
            );
        }

        if (
            request.totalUsageLimit() != null
            && request.perCustomerUsageLimit() != null
            && request.perCustomerUsageLimit()
                > request.totalUsageLimit()
        ) {
            throw invalid(
                "INVALID_USAGE_LIMIT",
                "Musteri limiti toplam limiti asamaz."
            );
        }

        validateScope(request);

        return code;
    }

    private void validateScope(PromotionRequest request) {

        List<Long> productIds = request.productIds() == null
            ? List.of() : request.productIds();

        List<Long> categoryIds = request.categoryIds() == null
            ? List.of() : request.categoryIds();

        if (
            new HashSet<>(productIds).size() != productIds.size()
            || new HashSet<>(categoryIds).size() != categoryIds.size()
        ) {
            throw invalid(
                "DUPLICATE_SCOPE_IDS",
                "Tekrarlanan kapsam kaydi bulunuyor."
            );
        }

        PromotionScope scope = request.scope();

        switch (scope) {

            case ALL_PRODUCTS -> {

                if (!productIds.isEmpty() || !categoryIds.isEmpty()) {
                    throw invalid(
                        "INVALID_PROMOTION_SCOPE",
                        "Tum urunler kapsaminda ID girilmemeli."
                    );
                }
            }

            case SELECTED_PRODUCTS -> {

                if (productIds.isEmpty() || !categoryIds.isEmpty()) {
                    throw invalid(
                        "INVALID_PROMOTION_SCOPE",
                        "Sadece urun ID'leri girilmeli."
                    );
                }

                if (
                    productRepository.findAllById(productIds).size()
                    != productIds.size()
                ) {
                    throw invalid(
                        "INVALID_PRODUCT_IDS",
                        "Bir veya daha fazla urun bulunamadi."
                    );
                }
            }

            case SELECTED_CATEGORIES -> {

                if (categoryIds.isEmpty() || !productIds.isEmpty()) {
                    throw invalid(
                        "INVALID_PROMOTION_SCOPE",
                        "Sadece kategori ID'leri girilmeli."
                    );
                }

                if (
                    categoryRepository.findAllById(categoryIds).size()
                    != categoryIds.size()
                ) {
                    throw invalid(
                        "INVALID_CATEGORY_IDS",
                        "Bir veya daha fazla kategori bulunamadi."
                    );
                }
            }
        }
    }

    public String normalizeCode(String code) {

        if (code == null || code.isBlank()) {
            return null;
        }

        return code.strip().toUpperCase(Locale.ROOT);
    }

    private ApiException invalid(String code, String message) {

        return new ApiException(
            HttpStatus.BAD_REQUEST,
            code,
            message
        );
    }
}