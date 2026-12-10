package babyshop.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import org.springframework.transaction.support
        .TransactionSynchronization;

import org.springframework.transaction.support
        .TransactionSynchronizationManager;

import org.springframework.web.multipart.MultipartFile;

import babyshop.dto.image.ProductImageResponse;
import babyshop.dto.image.ProductImageUpdateRequest;
import babyshop.dto.image.StoredFile;

import babyshop.entity.Product;
import babyshop.entity.ProductImage;

import babyshop.exception.ApiException;

import babyshop.mapper.ProductImageMapper;

import babyshop.repository.ProductRepository;
import babyshop.repository.ProductImageRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductImageService {

    private static final int MAX_IMAGES = 10;

    private final ProductRepository productRepository;

    private final ProductImageRepository imageRepository;

    private final FileStorageService fileStorageService;

    private final ProductImageMapper imageMapper;

    // ==========================================
    // UPLOAD
    // ==========================================

    @Transactional
    public ProductImageResponse upload(
            Long productId,
            MultipartFile file,
            String altText) {

        Product product = lockProduct(productId);

        List<ProductImage> images = imageRepository
                .findByProductIdOrderBySortOrderAscIdAsc(
                        productId
                );

        if (images.size() >= MAX_IMAGES) {

            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "IMAGE_LIMIT_EXCEEDED",
                    "Bir ürüne en fazla 10 görsel eklenebilir."
            );
        }

        if (altText != null && altText.length() > 255) {

            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_ALT_TEXT",
                    "Görsel açıklaması çok uzun."
            );
        }

        int sortOrder = images.stream()
                .mapToInt(ProductImage::getSortOrder)
                .max()
                .orElse(-1);

        if (sortOrder == Integer.MAX_VALUE) {

            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_SORT_ORDER",
                    "Görsel sırası yeniden düzenlenmelidir."
            );
        }

        StoredFile storedFile =
                fileStorageService.store(file);

        // Transaction başarısız olursa
        // yüklenen fiziksel dosyayı sil.

        TransactionSynchronizationManager
                .registerSynchronization(

                    new TransactionSynchronization() {

                        @Override
                        public void afterCompletion(
                                int status) {

                            if (status != STATUS_COMMITTED) {

                                fileStorageService
                                    .deleteQuietly(
                                        storedFile.fileName()
                                    );
                            }
                        }
                    }
                );

        ProductImage image = new ProductImage();

        image.setProduct(product);

        image.setFileName(storedFile.fileName());

        image.setImageUrl(storedFile.imageUrl());

        image.setContentType(storedFile.contentType());

        image.setFileSize(storedFile.fileSize());

        image.setAltText(altText);

        image.setPrimaryImage(images.isEmpty());

        image.setSortOrder(sortOrder + 1);

        return imageMapper.toResponse(
                imageRepository.saveAndFlush(image)
        );
    }

    // ==========================================
    // LIST
    // ==========================================

    @Transactional(readOnly = true)
    public List<ProductImageResponse> getImages(
            Long productId) {

        if (!productRepository.existsById(productId)) {

            throw productNotFound();
        }

        return imageRepository
                .findByProductIdOrderBySortOrderAscIdAsc(
                        productId
                )
                .stream()
                .map(imageMapper::toResponse)
                .toList();
    }

    // ==========================================
    // UPDATE
    // ==========================================

    @Transactional
    public ProductImageResponse update(
            Long productId,
            Long imageId,
            ProductImageUpdateRequest request) {

        lockProduct(productId);

        ProductImage image =
                findImage(productId, imageId);

        image.setAltText(request.altText());

        image.setSortOrder(request.sortOrder());

        return imageMapper.toResponse(
                imageRepository.saveAndFlush(image)
        );
    }

    // ==========================================
    // SET PRIMARY
    // ==========================================

    @Transactional
    public ProductImageResponse setPrimary(
            Long productId,
            Long imageId) {

        lockProduct(productId);

        ProductImage image =
                findImage(productId, imageId);

        if (image.isPrimaryImage()) {

            return imageMapper.toResponse(image);
        }

        imageRepository
                .findByProductIdAndPrimaryImageTrue(
                        productId
                )
                .ifPresent(current -> {

                    current.setPrimaryImage(false);

                    imageRepository.saveAndFlush(current);
                });

        image.setPrimaryImage(true);

        return imageMapper.toResponse(
                imageRepository.saveAndFlush(image)
        );
    }

    // ==========================================
    // DELETE
    // ==========================================

    @Transactional
    public void delete(
            Long productId,
            Long imageId) {

        lockProduct(productId);

        ProductImage image =
                findImage(productId, imageId);

        boolean wasPrimary = image.isPrimaryImage();

        String fileName = image.getFileName();

        imageRepository.delete(image);

        imageRepository.flush();

        if (wasPrimary) {

            List<ProductImage> remaining =
                    imageRepository
                        .findByProductIdOrderBySortOrderAscIdAsc(
                            productId
                        );

            if (!remaining.isEmpty()) {

                ProductImage newPrimary =
                        remaining.getFirst();

                newPrimary.setPrimaryImage(true);

                imageRepository.saveAndFlush(newPrimary);
            }
        }

        // Veritabanı işlemi başarıyla tamamlanırsa
        // fiziksel dosyayı sil.

        TransactionSynchronizationManager
                .registerSynchronization(

                    new TransactionSynchronization() {

                        @Override
                        public void afterCommit() {

                            fileStorageService
                                .deleteQuietly(fileName);
                        }
                    }
                );
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private Product lockProduct(Long productId) {

        return productRepository
                .findByIdForUpdate(productId)
                .orElseThrow(this::productNotFound);
    }

    private ProductImage findImage(
            Long productId,
            Long imageId) {

        return imageRepository
                .findByIdAndProductId(imageId, productId)
                .orElseThrow(() -> new ApiException(

                        HttpStatus.NOT_FOUND,
                        "IMAGE_NOT_FOUND",
                        "Ürün görseli bulunamadı."
                ));
    }

    private ApiException productNotFound() {

        return new ApiException(
                HttpStatus.NOT_FOUND,
                "PRODUCT_NOT_FOUND",
                "Ürün bulunamadı."
        );
    }
}