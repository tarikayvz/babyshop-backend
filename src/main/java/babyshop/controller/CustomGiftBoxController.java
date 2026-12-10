package babyshop.controller;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.common.PageResponse;

import babyshop.dto.customgiftbox.*;

import babyshop.service.CustomGiftBoxPublicService;
import babyshop.service.CustomGiftBoxPricingService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/custom-gift-box")
@RequiredArgsConstructor
public class CustomGiftBoxController {

    private final CustomGiftBoxPublicService
            publicService;

    private final CustomGiftBoxPricingService
            pricingService;

    // ==========================================
    // GET SETTINGS
    // ==========================================

    @GetMapping("/settings")
    public CustomGiftBoxPublicSettingsResponse getSettings() {

        return publicService.getSettings();
    }

    // ==========================================
    // GET ELIGIBLE PRODUCTS
    // ==========================================

    @GetMapping("/products")
    public PageResponse<CustomGiftBoxProductResponse> getProducts(

            @Valid @ModelAttribute
            CustomGiftBoxProductFilterRequest filter) {

        return publicService.getProducts(filter);
    }

    // ==========================================
    // CALCULATE PRICE
    // ==========================================

    @PostMapping("/calculate")
    public CustomGiftBoxCalculateResponse calculate(

            @Valid @RequestBody
            CustomGiftBoxCalculateRequest request) {

        return pricingService.calculate(request);
    }
}