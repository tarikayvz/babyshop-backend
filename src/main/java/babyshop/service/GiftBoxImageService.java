package babyshop.service;

import java.util.List;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import org.springframework.transaction.support.TransactionSynchronization;

import org.springframework.transaction.support.TransactionSynchronizationManager;

import org.springframework.web.multipart.MultipartFile;

import babyshop.dto.giftbox.*;

import babyshop.dto.image.StoredFile;

import babyshop.entity.GiftBox;
import babyshop.entity.GiftBoxImage;

import babyshop.exception.ApiException;

import babyshop.mapper.GiftBoxImageMapper;

import babyshop.repository.GiftBoxRepository;
import babyshop.repository.GiftBoxImageRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GiftBoxImageService {

    private static final int MAX_IMAGES = 10;

    private final GiftBoxRepository giftBoxRepository;

    private final GiftBoxImageRepository imageRepository;

    private final FileStorageService fileStorageService;

    private final GiftBoxImageMapper imageMapper;

    // ==========================================
    // UPLOAD IMAGE
    // ==========================================

    @Transactional
    public GiftBoxImageResponse upload(

            Long giftBoxId,

            MultipartFile file,

            String altText) {

        GiftBox giftBox = lockGiftBox(giftBoxId);

        List<GiftBoxImage> existingImages =

                imageRepository

                    .findByGiftBoxIdOrderBySortOrderAscIdAsc(
                        giftBoxId
                    );

        if (existingImages.size() >= MAX_IMAGES) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "IMAGE_LIMIT_EXCEEDED",

                    "Bir kutuya en fazla 10 görsel yüklenebilir."
            );
        }

        if (altText != null && altText.length() > 255) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "INVALID_ALT_TEXT",

                    "Görsel açıklaması en fazla 255 karakter olabilir."
            );
        }

        int maxSortOrder = existingImages.stream()

                .mapToInt(GiftBoxImage::getSortOrder)

                .max()

                .orElse(-1);

        if (maxSortOrder == Integer.MAX_VALUE) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "IMAGE_SORT_LIMIT_EXCEEDED",

                    "Görsel sıralama değeri sınırı aşıldı."
            );
        }

        int sortOrder = maxSortOrder + 1;

        StoredFile storedFile =
                fileStorageService.store(file);

        // Transaction başarısız olursa dosyayı sil.

        TransactionSynchronizationManager
            .registerSynchronization(

                new TransactionSynchronization() {

                    @Override
                    public void afterCompletion(int status) {

                        if (status != STATUS_COMMITTED) {

                            fileStorageService.deleteQuietly(

                                storedFile.fileName()
                            );
                        }
                    }
                }
            );

        GiftBoxImage image = new GiftBoxImage();

        image.setGiftBox(giftBox);

        image.setFileName(storedFile.fileName());

        image.setImageUrl(storedFile.imageUrl());

        image.setContentType(storedFile.contentType());

        image.setFileSize(storedFile.fileSize());

        image.setAltText(altText);

        image.setSortOrder(sortOrder);

        image.setPrimaryImage(existingImages.isEmpty());

        return imageMapper.toResponse(

                imageRepository.saveAndFlush(image)
        );
    }

    // ==========================================
    // GET IMAGES
    // ==========================================

    @Transactional(readOnly = true)
    public List<GiftBoxImageResponse> getImages(

            Long giftBoxId) {

        if (!giftBoxRepository.existsById(giftBoxId)) {

            throw giftBoxNotFound();
        }

        return imageRepository

                .findByGiftBoxIdOrderBySortOrderAscIdAsc(
                    giftBoxId
                )

                .stream()

                .map(imageMapper::toResponse)

                .toList();
    }

    // ==========================================
    // UPDATE IMAGE
    // ==========================================

    @Transactional
    public GiftBoxImageResponse update(

            Long giftBoxId,

            Long imageId,

            GiftBoxImageUpdateRequest request) {

        lockGiftBox(giftBoxId);

        GiftBoxImage image = findImage(

                giftBoxId,

                imageId
        );

        image.setAltText(request.altText());

        image.setSortOrder(request.sortOrder());

        return imageMapper.toResponse(

                imageRepository.saveAndFlush(image)
        );
    }

    // ==========================================
    // SET PRIMARY IMAGE
    // ==========================================

    @Transactional
    public GiftBoxImageResponse setPrimary(

            Long giftBoxId,

            Long imageId) {

        lockGiftBox(giftBoxId);

        GiftBoxImage targetImage = findImage(

                giftBoxId,

                imageId
        );

        if (targetImage.isPrimaryImage()) {

            return imageMapper.toResponse(targetImage);
        }

        imageRepository

            .findByGiftBoxIdAndPrimaryImageTrue(
                giftBoxId
            )

            .ifPresent(oldPrimary -> {

                oldPrimary.setPrimaryImage(false);

                imageRepository.saveAndFlush(oldPrimary);
            });

        targetImage.setPrimaryImage(true);

        return imageMapper.toResponse(

                imageRepository.saveAndFlush(targetImage)
        );
    }

    // ==========================================
    // DELETE IMAGE
    // ==========================================

    @Transactional
    public void delete(

            Long giftBoxId,

            Long imageId) {

        lockGiftBox(giftBoxId);

        GiftBoxImage image = findImage(

                giftBoxId,

                imageId
        );

        boolean wasPrimary = image.isPrimaryImage();

        String fileName = image.getFileName();

        imageRepository.delete(image);

        imageRepository.flush();

        if (wasPrimary) {

            List<GiftBoxImage> remainingImages =

                imageRepository

                    .findByGiftBoxIdOrderBySortOrderAscIdAsc(
                        giftBoxId
                    );

            if (!remainingImages.isEmpty()) {

                GiftBoxImage newPrimary =
                        remainingImages.get(0);

                newPrimary.setPrimaryImage(true);

                imageRepository.saveAndFlush(newPrimary);
            }
        }

        // Veritabanı işlemi başarılı olduktan sonra
        // fiziksel dosyayı sil.

        TransactionSynchronizationManager
            .registerSynchronization(

                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {

                        fileStorageService.deleteQuietly(
                            fileName
                        );
                    }
                }
            );
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private GiftBox lockGiftBox(Long giftBoxId) {

        return giftBoxRepository

                .findByIdForUpdate(giftBoxId)

                .orElseThrow(this::giftBoxNotFound);
    }

    private GiftBoxImage findImage(

            Long giftBoxId,

            Long imageId) {

        return imageRepository

                .findByIdAndGiftBoxId(

                    imageId,

                    giftBoxId
                )

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "GIFT_BOX_IMAGE_NOT_FOUND",

                    "Hediye kutusu görseli bulunamadı."
                ));
    }

    private ApiException giftBoxNotFound() {

        return new ApiException(

                HttpStatus.NOT_FOUND,

                "GIFT_BOX_NOT_FOUND",

                "Hediye kutusu bulunamadı."
        );
    }
}