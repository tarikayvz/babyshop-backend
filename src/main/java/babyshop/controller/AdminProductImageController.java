package babyshop.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import babyshop.dto.image.ProductImageResponse;
import babyshop.dto.image.ProductImageUpdateRequest;

import babyshop.service.ProductImageService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/products/{productId}/images")
@RequiredArgsConstructor
public class AdminProductImageController {

    private final ProductImageService imageService;

    @PostMapping(
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ProductImageResponse> upload(

            @PathVariable Long productId,

            @RequestParam("file") MultipartFile file,

            @RequestParam(required = false)
            String altText) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                    imageService.upload(
                        productId,
                        file,
                        altText
                    )
                );
    }

    @GetMapping
    public List<ProductImageResponse> getImages(
            @PathVariable Long productId) {

        return imageService.getImages(productId);
    }

    @PutMapping("/{imageId}")
    public ProductImageResponse update(

            @PathVariable Long productId,

            @PathVariable Long imageId,

            @Valid @RequestBody
            ProductImageUpdateRequest request) {

        return imageService.update(
                productId,
                imageId,
                request
        );
    }

    @PatchMapping("/{imageId}/primary")
    public ProductImageResponse setPrimary(

            @PathVariable Long productId,

            @PathVariable Long imageId) {

        return imageService.setPrimary(
                productId,
                imageId
        );
    }

    @DeleteMapping("/{imageId}")
    public ResponseEntity<Void> delete(

            @PathVariable Long productId,

            @PathVariable Long imageId) {

        imageService.delete(productId, imageId);

        return ResponseEntity.noContent().build();
    }
}