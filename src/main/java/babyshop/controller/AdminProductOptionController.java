package babyshop.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import babyshop.dto.variant.*;

import babyshop.service.ProductOptionService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/products/{productId}/options")
@RequiredArgsConstructor
public class AdminProductOptionController {

    private final ProductOptionService optionService;

    @PostMapping
    public ResponseEntity<ProductOptionResponse> createOption(

            @PathVariable Long productId,

            @Valid @RequestBody
            ProductOptionRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                    optionService.createOption(
                        productId,
                        request
                    )
                );
    }

    @GetMapping
    public List<ProductOptionResponse> getOptions(
            @PathVariable Long productId) {

        return optionService.getOptions(productId);
    }

    @PutMapping("/{optionId}")
    public ProductOptionResponse updateOption(

            @PathVariable Long productId,

            @PathVariable Long optionId,

            @Valid @RequestBody
            ProductOptionRequest request) {

        return optionService.updateOption(
                productId,
                optionId,
                request
        );
    }

    @DeleteMapping("/{optionId}")
    public ResponseEntity<Void> deleteOption(

            @PathVariable Long productId,

            @PathVariable Long optionId) {

        optionService.deleteOption(
                productId,
                optionId
        );

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{optionId}/values")
    public ResponseEntity<ProductOptionValueResponse> createValue(

            @PathVariable Long productId,

            @PathVariable Long optionId,

            @Valid @RequestBody
            ProductOptionValueRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                    optionService.createValue(
                        productId,
                        optionId,
                        request
                    )
                );
    }

    @PutMapping("/{optionId}/values/{valueId}")
    public ProductOptionValueResponse updateValue(

            @PathVariable Long productId,

            @PathVariable Long optionId,

            @PathVariable Long valueId,

            @Valid @RequestBody
            ProductOptionValueRequest request) {

        return optionService.updateValue(
                productId,
                optionId,
                valueId,
                request
        );
    }

    @DeleteMapping("/{optionId}/values/{valueId}")
    public ResponseEntity<Void> deleteValue(

            @PathVariable Long productId,

            @PathVariable Long optionId,

            @PathVariable Long valueId) {

        optionService.deleteValue(
                productId,
                optionId,
                valueId
        );

        return ResponseEntity.noContent().build();
    }
}