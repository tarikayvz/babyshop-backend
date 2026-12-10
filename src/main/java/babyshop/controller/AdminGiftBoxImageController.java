package babyshop.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import org.springframework.web.bind.annotation.*;

import org.springframework.web.multipart.MultipartFile;

import babyshop.dto.giftbox.*;

import babyshop.service.GiftBoxImageService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/gift-boxes/{giftBoxId}/images")
@RequiredArgsConstructor
public class AdminGiftBoxImageController {

    private final GiftBoxImageService imageService;

    // ==========================================
    // UPLOAD
    // ==========================================

    @PostMapping(
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @ResponseStatus(HttpStatus.CREATED)
    public GiftBoxImageResponse upload(

            @PathVariable Long giftBoxId,

            @RequestParam("file")
            MultipartFile file,

            @RequestParam(required = false)
            String altText) {

        return imageService.upload(

                giftBoxId,

                file,

                altText
        );
    }

    // ==========================================
    // GET IMAGES
    // ==========================================

    @GetMapping
    public List<GiftBoxImageResponse> getImages(

            @PathVariable Long giftBoxId) {

        return imageService.getImages(giftBoxId);
    }

    // ==========================================
    // UPDATE
    // ==========================================

    @PutMapping("/{imageId}")
    public GiftBoxImageResponse update(

            @PathVariable Long giftBoxId,

            @PathVariable Long imageId,

            @Valid @RequestBody
            GiftBoxImageUpdateRequest request) {

        return imageService.update(

                giftBoxId,

                imageId,

                request
        );
    }

    // ==========================================
    // PRIMARY IMAGE
    // ==========================================

    @PatchMapping("/{imageId}/primary")
    public GiftBoxImageResponse setPrimary(

            @PathVariable Long giftBoxId,

            @PathVariable Long imageId) {

        return imageService.setPrimary(

                giftBoxId,

                imageId
        );
    }

    // ==========================================
    // DELETE
    // ==========================================

    @DeleteMapping("/{imageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(

            @PathVariable Long giftBoxId,

            @PathVariable Long imageId) {

        imageService.delete(

                giftBoxId,

                imageId
        );
    }
}