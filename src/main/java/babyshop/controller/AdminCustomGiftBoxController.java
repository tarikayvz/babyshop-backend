package babyshop.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.customgiftbox.*;

import babyshop.service.CustomGiftBoxAdminService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/custom-gift-box")
@RequiredArgsConstructor
public class AdminCustomGiftBoxController {

    private final CustomGiftBoxAdminService service;

    // ==========================================
    // GET SETTINGS
    // ==========================================

    @GetMapping("/settings")
    public CustomGiftBoxSettingsResponse getSettings() {

        return service.getSettings();
    }

    // ==========================================
    // UPDATE SETTINGS
    // ==========================================

    @PutMapping("/settings")
    public CustomGiftBoxSettingsResponse updateSettings(

            @Valid @RequestBody
            CustomGiftBoxSettingsRequest request) {

        return service.updateSettings(request);
    }

    // ==========================================
    // GET DISCOUNT TIERS
    // ==========================================

    @GetMapping("/discount-tiers")
    public List<CustomGiftBoxDiscountTierResponse> getTiers() {

        return service.getTiers();
    }

    // ==========================================
    // GET DISCOUNT TIER
    // ==========================================

    @GetMapping("/discount-tiers/{tierId}")
    public CustomGiftBoxDiscountTierResponse getTier(

            @PathVariable Long tierId) {

        return service.getTier(tierId);
    }

    // ==========================================
    // CREATE DISCOUNT TIER
    // ==========================================

    @PostMapping("/discount-tiers")
    @ResponseStatus(HttpStatus.CREATED)
    public CustomGiftBoxDiscountTierResponse createTier(

            @Valid @RequestBody
            CustomGiftBoxDiscountTierRequest request) {

        return service.createTier(request);
    }

    // ==========================================
    // UPDATE DISCOUNT TIER
    // ==========================================

    @PutMapping("/discount-tiers/{tierId}")
    public CustomGiftBoxDiscountTierResponse updateTier(

            @PathVariable Long tierId,

            @Valid @RequestBody
            CustomGiftBoxDiscountTierRequest request) {

        return service.updateTier(

                tierId,

                request
        );
    }

    // ==========================================
    // ACTIVATE DISCOUNT TIER
    // ==========================================

    @PatchMapping("/discount-tiers/{tierId}/activate")
    public CustomGiftBoxDiscountTierResponse activateTier(

            @PathVariable Long tierId) {

        return service.changeTierStatus(

                tierId,

                true
        );
    }

    // ==========================================
    // DEACTIVATE DISCOUNT TIER
    // ==========================================

    @PatchMapping("/discount-tiers/{tierId}/deactivate")
    public CustomGiftBoxDiscountTierResponse deactivateTier(

            @PathVariable Long tierId) {

        return service.changeTierStatus(

                tierId,

                false
        );
    }

    // ==========================================
    // DELETE DISCOUNT TIER
    // ==========================================

    @DeleteMapping("/discount-tiers/{tierId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTier(

            @PathVariable Long tierId) {

        service.deleteTier(tierId);
    }
}