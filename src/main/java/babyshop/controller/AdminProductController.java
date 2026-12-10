package babyshop.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import babyshop.dto.common.PageResponse;
import babyshop.dto.product.ProductRequest;
import babyshop.dto.product.ProductResponse;
import babyshop.enums.ProductStatus;
import babyshop.service.ProductService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/products")
@RequiredArgsConstructor
public class AdminProductController {

    private final ProductService productService;

    @PostMapping
    public ResponseEntity<ProductResponse> create(
            @Valid @RequestBody ProductRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(productService.create(request));
    }

    @GetMapping
    public PageResponse<ProductResponse> getAll(

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "20") int size) {

        return productService.getAll(page, size);
    }

    @GetMapping("/{id}")
    public ProductResponse getById(
            @PathVariable Long id) {

        return productService.getById(id);
    }

    @PutMapping("/{id}")
    public ProductResponse update(
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request) {

        return productService.update(id, request);
    }

    @PatchMapping("/{id}/publish")
    public ProductResponse publish(
            @PathVariable Long id) {

        return productService.changeStatus(
                id,
                ProductStatus.ACTIVE
        );
    }

    @PatchMapping("/{id}/draft")
    public ProductResponse draft(
            @PathVariable Long id) {

        return productService.changeStatus(
                id,
                ProductStatus.DRAFT
        );
    }

    @PatchMapping("/{id}/archive")
    public ProductResponse archive(
            @PathVariable Long id) {

        return productService.changeStatus(
                id,
                ProductStatus.ARCHIVED
        );
    }
}