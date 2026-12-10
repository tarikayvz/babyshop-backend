package babyshop.controller;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.common.PageResponse;
import babyshop.dto.product.ProductFilterRequest;
import babyshop.dto.product.ProductResponse;

import babyshop.service.PublicProductService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final PublicProductService productService;

    // ==========================================
    // LIST AND FILTER
    // ==========================================

    @GetMapping
    public PageResponse<ProductResponse> getProducts(

            @Valid
            @ModelAttribute
            ProductFilterRequest filter) {

        return productService.getProducts(filter);
    }

    // ==========================================
    // PRODUCT DETAIL
    // ==========================================

    @GetMapping("/{slug}")
    public ProductResponse getProduct(
            @PathVariable String slug) {

        return productService.getBySlug(slug);
    }
}