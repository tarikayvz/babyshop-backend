package babyshop.service;

import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.shipping.ShippingMethodRequest;
import babyshop.dto.shipping.ShippingMethodResponse;

import babyshop.entity.ShippingCarrier;
import babyshop.entity.ShippingMethod;

import babyshop.exception.ApiException;

import babyshop.mapper.ShippingMethodMapper;

import babyshop.repository.ShippingCarrierRepository;
import babyshop.repository.ShippingMethodRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ShippingMethodService {

    private final ShippingMethodRepository methodRepository;

    private final ShippingCarrierRepository carrierRepository;

    private final ShippingMethodMapper methodMapper;

    private final ShippingConfigurationLockService lockService;

    // ==========================================
    // CREATE
    // ==========================================

    @Transactional
    public ShippingMethodResponse create(
            ShippingMethodRequest request
    ) {

        lockService.lockConfiguration();

        validateDeliveryDays(request);

        ShippingCarrier carrier =
                findCarrier(request.carrierId());

        if (!carrier.isActive()) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "SHIPPING_CARRIER_INACTIVE",

                "Pasif kargo firmasina gonderim "
                    + "yontemi eklenemez"
            );
        }

        String code = normalizeCode(request.code());

        if (methodRepository.existsByCodeIgnoreCase(code)) {

            throw duplicateCode();
        }

        ShippingMethod method = new ShippingMethod();

        method.setCarrier(carrier);

        method.setCode(code);

        method.setCurrency("TRY");

        method.setActive(true);

        method.setDefaultMethod(false);

        applyRequest(method, request);

        if (methodRepository.findByDefaultMethodTrue().isEmpty()) {

            method.setDefaultMethod(true);
        }

        return methodMapper.toResponse(

                methodRepository.saveAndFlush(method)
        );
    }

    // ==========================================
    // UPDATE
    // ==========================================

    @Transactional
    public ShippingMethodResponse update(

            Long methodId,

            ShippingMethodRequest request
    ) {

        lockService.lockConfiguration();

        validateDeliveryDays(request);

        ShippingMethod method = lockMethod(methodId);

        if (!method.getCarrier().getId()
                .equals(request.carrierId())) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "SHIPPING_METHOD_CARRIER_IMMUTABLE",

                "Gonderim yonteminin kargo firmasi "
                    + "degistirilemez"
            );
        }

        String code = normalizeCode(request.code());

        if (!method.getCode().equals(code)) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "SHIPPING_METHOD_CODE_IMMUTABLE",

                "Gonderim yontemi kodu degistirilemez"
            );
        }

        applyRequest(method, request);

        return methodMapper.toResponse(

                methodRepository.saveAndFlush(method)
        );
    }

    // ==========================================
    // GET ALL
    // ==========================================

    @Transactional(readOnly = true)
    public List<ShippingMethodResponse> getAll(
            Long carrierId
    ) {

        List<ShippingMethod> methods;

        if (carrierId == null) {

            methods = methodRepository
                    .findAllByOrderBySortOrderAscNameAsc();

        } else {

            findCarrier(carrierId);

            methods = methodRepository
                    .findByCarrierIdOrderBySortOrderAscNameAsc(
                        carrierId
                    );
        }

        return methods.stream()

                .map(methodMapper::toResponse)

                .toList();
    }

    // ==========================================
    // GET BY ID
    // ==========================================

    @Transactional(readOnly = true)
    public ShippingMethodResponse getById(Long methodId) {

        ShippingMethod method = methodRepository

                .findById(methodId)

                .orElseThrow(this::methodNotFound);

        return methodMapper.toResponse(method);
    }

    // ==========================================
    // CHANGE STATUS
    // ==========================================

    @Transactional
    public ShippingMethodResponse changeStatus(

            Long methodId,

            boolean active
    ) {

        lockService.lockConfiguration();

        ShippingMethod method = lockMethod(methodId);

        if (method.isActive() == active) {

            return methodMapper.toResponse(method);
        }

        if (!active && method.isDefaultMethod()) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "DEFAULT_SHIPPING_METHOD",

                "Varsayilan gonderim yontemi "
                    + "pasiflestirilemez"
            );
        }

        if (active && !method.getCarrier().isActive()) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "SHIPPING_CARRIER_INACTIVE",

                "Once kargo firmasi aktiflestirilmelidir"
            );
        }

        method.setActive(active);

        return methodMapper.toResponse(

                methodRepository.saveAndFlush(method)
        );
    }

    // ==========================================
    // SET DEFAULT METHOD
    // ==========================================

    @Transactional
    public ShippingMethodResponse setDefault(Long methodId) {

        lockService.lockConfiguration();

        ShippingMethod method = lockMethod(methodId);

        if (!method.isAvailable()) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "SHIPPING_METHOD_UNAVAILABLE",

                "Pasif gonderim yontemi varsayilan yapilamaz"
            );
        }

        if (method.isDefaultMethod()) {

            return methodMapper.toResponse(method);
        }

        methodRepository.findDefaultForUpdate()

            .ifPresent(currentDefault -> {

                currentDefault.setDefaultMethod(false);

                methodRepository.saveAndFlush(currentDefault);
            });

        method.setDefaultMethod(true);

        return methodMapper.toResponse(

                methodRepository.saveAndFlush(method)
        );
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private void applyRequest(

            ShippingMethod method,

            ShippingMethodRequest request
    ) {

        method.setName(request.name().trim());

        method.setDescription(
                normalizeNullable(request.description())
        );

        method.setPrice(request.price());

        method.setFreeShippingThreshold(
                request.freeShippingThreshold()
        );

        method.setMinDeliveryDays(
                request.minDeliveryDays()
        );

        method.setMaxDeliveryDays(
                request.maxDeliveryDays()
        );

        method.setSortOrder(request.sortOrder());
    }

    private void validateDeliveryDays(
            ShippingMethodRequest request
    ) {

        if (request.minDeliveryDays()
                > request.maxDeliveryDays()) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_DELIVERY_DAYS",

                "Minimum teslimat suresi maksimum "
                    + "teslimat suresinden buyuk olamaz"
            );
        }
    }

    private ShippingCarrier findCarrier(Long carrierId) {

        return carrierRepository.findById(carrierId)

            .orElseThrow(() -> new ApiException(

                HttpStatus.NOT_FOUND,

                "SHIPPING_CARRIER_NOT_FOUND",

                "Kargo firmasi bulunamadi"
            ));
    }

    private ShippingMethod lockMethod(Long methodId) {

        return methodRepository

                .findByIdForUpdate(methodId)

                .orElseThrow(this::methodNotFound);
    }

    private String normalizeCode(String code) {

        return code.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeNullable(String value) {

        return value == null || value.isBlank()

                ? null

                : value.trim();
    }

    private ApiException methodNotFound() {

        return new ApiException(

            HttpStatus.NOT_FOUND,

            "SHIPPING_METHOD_NOT_FOUND",

            "Gonderim yontemi bulunamadi"
        );
    }

    private ApiException duplicateCode() {

        return new ApiException(

            HttpStatus.CONFLICT,

            "SHIPPING_METHOD_CODE_EXISTS",

            "Bu gonderim yontemi kodu zaten kullaniliyor"
        );
    }
}