package babyshop.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import babyshop.dto.variant.ProductVariantRequest;
import babyshop.dto.variant.ProductVariantResponse;

import babyshop.service.ProductVariantService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/products/{productId}/variants")
@RequiredArgsConstructor
public class AdminProductVariantController {

    private final ProductVariantService variantService;

    @PostMapping
    public ResponseEntity<ProductVariantResponse> create(

            @PathVariable Long productId,

            @Valid @RequestBody
            ProductVariantRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                    variantService.create(
                        productId,
                        request
                    )
                );
    }

    @GetMapping
    public List<ProductVariantResponse> getVariants(
            @PathVariable Long productId) {

        return variantService.getVariants(productId);
    }

    @GetMapping("/{variantId}")
    public ProductVariantResponse getById(

            @PathVariable Long productId,

            @PathVariable Long variantId) {

        return variantService.getById(
                productId,
                variantId
        );
    }

    @PutMapping("/{variantId}")
    public ProductVariantResponse update(

            @PathVariable Long productId,

            @PathVariable Long variantId,

            @Valid @RequestBody
            ProductVariantRequest request) {

        return variantService.update(
                productId,
                variantId,
                request
        );
    }

    @PatchMapping("/{variantId}/activate")
    public ProductVariantResponse activate(

            @PathVariable Long productId,

            @PathVariable Long variantId) {

        return variantService.changeStatus(
                productId,
                variantId,
                true
        );
    }

    @PatchMapping("/{variantId}/deactivate")
    public ProductVariantResponse deactivate(

            @PathVariable Long productId,

            @PathVariable Long variantId) {

        return variantService.changeStatus(
                productId,
                variantId,
                false
        );
    }
}