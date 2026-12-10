package babyshop.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.variant.*;

import babyshop.entity.Product;
import babyshop.entity.ProductOption;
import babyshop.entity.ProductOptionValue;

import babyshop.exception.ApiException;

import babyshop.mapper.ProductOptionMapper;

import babyshop.repository.ProductRepository;
import babyshop.repository.ProductOptionRepository;
import babyshop.repository.ProductOptionValueRepository;
import babyshop.repository.ProductVariantRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductOptionService {

    private static final int MAX_OPTIONS = 10;

    private static final int MAX_VALUES = 50;

    private final ProductRepository productRepository;

    private final ProductOptionRepository optionRepository;

    private final ProductOptionValueRepository valueRepository;

    private final ProductVariantRepository variantRepository;

    private final ProductOptionMapper optionMapper;

    // ==========================================
    // CREATE OPTION
    // ==========================================

    @Transactional
    public ProductOptionResponse createOption(
            Long productId,
            ProductOptionRequest request) {

        Product product = lockProduct(productId);

        if (variantRepository.existsByProductId(productId)) {

            throw conflict(
                    "PRODUCT_HAS_VARIANTS",
                    "Varyantı bulunan ürüne yeni seçenek türü eklenemez."
            );
        }

        if (optionRepository.countByProductId(productId)
                >= MAX_OPTIONS) {

            throw badRequest(
                    "OPTION_LIMIT_EXCEEDED",
                    "En fazla 10 seçenek türü eklenebilir."
            );
        }

        String name = request.name().trim();

        if (optionRepository
                .existsByProductIdAndNameIgnoreCase(
                        productId,
                        name
                )) {

            throw duplicateOption();
        }

        ProductOption option = new ProductOption();

        option.setProduct(product);

        option.setName(name);

        option.setSortOrder(request.sortOrder());

        option = optionRepository.saveAndFlush(option);

        return optionMapper.toResponse(
                option,
                List.of()
        );
    }

    // ==========================================
    // UPDATE OPTION
    // ==========================================

    @Transactional
    public ProductOptionResponse updateOption(
            Long productId,
            Long optionId,
            ProductOptionRequest request) {

        lockProduct(productId);

        ProductOption option =
                findOption(productId, optionId);

        String name = request.name().trim();

        if (optionRepository
                .existsByProductIdAndNameIgnoreCaseAndIdNot(
                        productId,
                        name,
                        optionId
                )) {

            throw duplicateOption();
        }

        option.setName(name);

        option.setSortOrder(request.sortOrder());

        optionRepository.saveAndFlush(option);

        return mapOption(option);
    }

    // ==========================================
    // LIST OPTIONS
    // ==========================================

    @Transactional(readOnly = true)
    public List<ProductOptionResponse> getOptions(
            Long productId) {

        if (!productRepository.existsById(productId)) {

            throw productNotFound();
        }

        return optionRepository
                .findByProductIdOrderBySortOrderAscIdAsc(
                        productId
                )
                .stream()
                .map(this::mapOption)
                .toList();
    }

    // ==========================================
    // DELETE OPTION
    // ==========================================

    @Transactional
    public void deleteOption(
            Long productId,
            Long optionId) {

        lockProduct(productId);

        ProductOption option =
                findOption(productId, optionId);

        if (variantRepository.existsByProductId(productId)) {

            throw conflict(
                    "PRODUCT_HAS_VARIANTS",
                    "Varyantı bulunan ürünün seçenek türü silinemez."
            );
        }

        optionRepository.delete(option);

        optionRepository.flush();
    }

    // ==========================================
    // CREATE OPTION VALUE
    // ==========================================

    @Transactional
    public ProductOptionValueResponse createValue(
            Long productId,
            Long optionId,
            ProductOptionValueRequest request) {

        lockProduct(productId);

        ProductOption option =
                findOption(productId, optionId);

        if (valueRepository.countByOptionId(optionId)
                >= MAX_VALUES) {

            throw badRequest(
                    "OPTION_VALUE_LIMIT_EXCEEDED",
                    "Bir seçeneğe en fazla 50 değer eklenebilir."
            );
        }

        String value = request.value().trim();

        if (valueRepository
                .existsByOptionIdAndValueIgnoreCase(
                        optionId,
                        value
                )) {

            throw duplicateValue();
        }

        ProductOptionValue optionValue =
                new ProductOptionValue();

        optionValue.setOption(option);

        optionValue.setValue(value);

        optionValue.setSortOrder(request.sortOrder());

        return optionMapper.toValueResponse(
                valueRepository.saveAndFlush(optionValue)
        );
    }

    // ==========================================
    // UPDATE OPTION VALUE
    // ==========================================

    @Transactional
    public ProductOptionValueResponse updateValue(
            Long productId,
            Long optionId,
            Long valueId,
            ProductOptionValueRequest request) {

        lockProduct(productId);

        findOption(productId, optionId);

        ProductOptionValue optionValue =
                findValue(optionId, valueId);

        String value = request.value().trim();

        if (valueRepository
                .existsByOptionIdAndValueIgnoreCaseAndIdNot(
                        optionId,
                        value,
                        valueId
                )) {

            throw duplicateValue();
        }

        optionValue.setValue(value);

        optionValue.setSortOrder(request.sortOrder());

        return optionMapper.toValueResponse(
                valueRepository.saveAndFlush(optionValue)
        );
    }

    // ==========================================
    // DELETE OPTION VALUE
    // ==========================================

    @Transactional
    public void deleteValue(
            Long productId,
            Long optionId,
            Long valueId) {

        lockProduct(productId);

        findOption(productId, optionId);

        ProductOptionValue value =
                findValue(optionId, valueId);

        if (variantRepository
                .existsByOptionValues_Id(valueId)) {

            throw conflict(
                    "OPTION_VALUE_IN_USE",
                    "Bu seçenek değeri bir varyantta kullanılıyor."
            );
        }

        valueRepository.delete(value);

        valueRepository.flush();
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private ProductOptionResponse mapOption(
            ProductOption option) {

        List<ProductOptionValue> values =
                valueRepository
                    .findByOptionIdOrderBySortOrderAscIdAsc(
                        option.getId()
                    );

        return optionMapper.toResponse(option, values);
    }

    private Product lockProduct(Long productId) {

        return productRepository
                .findByIdForUpdate(productId)
                .orElseThrow(this::productNotFound);
    }

    private ProductOption findOption(
            Long productId,
            Long optionId) {

        return optionRepository
                .findByIdAndProductId(
                        optionId,
                        productId
                )
                .orElseThrow(() -> new ApiException(

                        HttpStatus.NOT_FOUND,
                        "OPTION_NOT_FOUND",
                        "Ürün seçeneği bulunamadı."
                ));
    }

    private ProductOptionValue findValue(
            Long optionId,
            Long valueId) {

        return valueRepository
                .findByIdAndOptionId(
                        valueId,
                        optionId
                )
                .orElseThrow(() -> new ApiException(

                        HttpStatus.NOT_FOUND,
                        "OPTION_VALUE_NOT_FOUND",
                        "Seçenek değeri bulunamadı."
                ));
    }

    private ApiException productNotFound() {

        return new ApiException(

                HttpStatus.NOT_FOUND,
                "PRODUCT_NOT_FOUND",
                "Ürün bulunamadı."
        );
    }

    private ApiException duplicateOption() {

        return conflict(

                "OPTION_ALREADY_EXISTS",
                "Bu seçenek zaten mevcut."
        );
    }

    private ApiException duplicateValue() {

        return conflict(

                "OPTION_VALUE_ALREADY_EXISTS",
                "Bu seçenek değeri zaten mevcut."
        );
    }

    private ApiException conflict(
            String code,
            String message) {

        return new ApiException(
                HttpStatus.CONFLICT,
                code,
                message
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