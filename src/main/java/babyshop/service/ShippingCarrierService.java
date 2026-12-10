package babyshop.service;

import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.shipping.ShippingCarrierRequest;
import babyshop.dto.shipping.ShippingCarrierResponse;

import babyshop.entity.ShippingCarrier;

import babyshop.exception.ApiException;

import babyshop.mapper.ShippingCarrierMapper;

import babyshop.repository.ShippingCarrierRepository;
import babyshop.repository.ShippingMethodRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ShippingCarrierService {

    private final ShippingCarrierRepository carrierRepository;

    private final ShippingMethodRepository methodRepository;

    private final ShippingCarrierMapper carrierMapper;

    private final ShippingUrlService urlService;

    private final ShippingConfigurationLockService lockService;

    // ==========================================
    // CREATE
    // ==========================================

    @Transactional
    public ShippingCarrierResponse create(
            ShippingCarrierRequest request
    ) {

        lockService.lockConfiguration();

        String code = normalizeCode(request.code());

        if (carrierRepository.existsByCodeIgnoreCase(code)) {

            throw duplicateCode();
        }

        ShippingCarrier carrier = new ShippingCarrier();

        carrier.setCode(code);

        carrier.setActive(true);

        applyRequest(carrier, request);

        ShippingCarrier savedCarrier =
                carrierRepository.saveAndFlush(carrier);

        return carrierMapper.toResponse(savedCarrier);
    }

    // ==========================================
    // UPDATE
    // ==========================================

    @Transactional
    public ShippingCarrierResponse update(

            Long carrierId,

            ShippingCarrierRequest request
    ) {

        lockService.lockConfiguration();

        ShippingCarrier carrier = lockCarrier(carrierId);

        String code = normalizeCode(request.code());

        if (!carrier.getCode().equals(code)) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "SHIPPING_CARRIER_CODE_IMMUTABLE",

                "Kargo firmasi kodu degistirilemez"
            );
        }

        applyRequest(carrier, request);

        return carrierMapper.toResponse(

                carrierRepository.saveAndFlush(carrier)
        );
    }

    // ==========================================
    // GET ALL
    // ==========================================

    @Transactional(readOnly = true)
    public List<ShippingCarrierResponse> getAll() {

        return carrierRepository

                .findAllByOrderBySortOrderAscNameAsc()

                .stream()

                .map(carrierMapper::toResponse)

                .toList();
    }

    // ==========================================
    // GET BY ID
    // ==========================================

    @Transactional(readOnly = true)
    public ShippingCarrierResponse getById(Long carrierId) {

        ShippingCarrier carrier = carrierRepository

                .findById(carrierId)

                .orElseThrow(this::carrierNotFound);

        return carrierMapper.toResponse(carrier);
    }

    // ==========================================
    // CHANGE STATUS
    // ==========================================

    @Transactional
    public ShippingCarrierResponse changeStatus(

            Long carrierId,

            boolean active
    ) {

        lockService.lockConfiguration();

        ShippingCarrier carrier = lockCarrier(carrierId);

        if (carrier.isActive() == active) {

            return carrierMapper.toResponse(carrier);
        }

        if (!active

                && methodRepository
                    .existsByCarrierIdAndDefaultMethodTrue(
                        carrierId
                    )) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "DEFAULT_SHIPPING_CARRIER",

                "Varsayilan gonderim yontemine sahip "
                    + "kargo firmasi pasiflestirilemez"
            );
        }

        carrier.setActive(active);

        return carrierMapper.toResponse(

                carrierRepository.saveAndFlush(carrier)
        );
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private void applyRequest(

            ShippingCarrier carrier,

            ShippingCarrierRequest request
    ) {

        carrier.setName(request.name().trim());

        carrier.setDescription(
                normalizeNullable(request.description())
        );

        carrier.setLogoUrl(
                urlService.normalizeHttpsUrl(request.logoUrl())
        );

        carrier.setWebsiteUrl(
                urlService.normalizeHttpsUrl(request.websiteUrl())
        );

        carrier.setTrackingUrlTemplate(

                urlService.normalizeTrackingTemplate(
                    request.trackingUrlTemplate()
                )
        );

        carrier.setSortOrder(request.sortOrder());
    }

    private ShippingCarrier lockCarrier(Long carrierId) {

        return carrierRepository

                .findByIdForUpdate(carrierId)

                .orElseThrow(this::carrierNotFound);
    }

    private String normalizeCode(String code) {

        return code.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeNullable(String value) {

        return value == null || value.isBlank()

                ? null

                : value.trim();
    }

    private ApiException carrierNotFound() {

        return new ApiException(

            HttpStatus.NOT_FOUND,

            "SHIPPING_CARRIER_NOT_FOUND",

            "Kargo firmasi bulunamadi"
        );
    }

    private ApiException duplicateCode() {

        return new ApiException(

            HttpStatus.CONFLICT,

            "SHIPPING_CARRIER_CODE_EXISTS",

            "Bu kargo firmasi kodu zaten kullaniliyor"
        );
    }
}