package babyshop.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import babyshop.dto.review.ReviewImageResponse;

import babyshop.service.ReviewImageService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/reviews/{reviewId}/images")
@RequiredArgsConstructor
public class CustomerReviewImageController {

    private final ReviewImageService reviewImageService;

    // ==========================================
    // UPLOAD REVIEW IMAGE
    // ==========================================

    @PostMapping(
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewImageResponse uploadImage(

        @AuthenticationPrincipal Jwt jwt,

        @PathVariable Long reviewId,

        @RequestParam("file")
        MultipartFile file,

        @RequestParam(
            value = "altText",
            required = false
        )
        String altText

    ) {

        return reviewImageService.uploadImage(
            getUserId(jwt),
            reviewId,
            file,
            altText
        );
    }

    // ==========================================
    // GET REVIEW IMAGES
    // ==========================================

    @GetMapping
    public List<ReviewImageResponse> getImages(

        @AuthenticationPrincipal Jwt jwt,

        @PathVariable Long reviewId

    ) {

        return reviewImageService.getImages(
            getUserId(jwt),
            reviewId
        );
    }

    // ==========================================
    // DELETE REVIEW IMAGE
    // ==========================================

    @DeleteMapping("/{imageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteImage(

        @AuthenticationPrincipal Jwt jwt,

        @PathVariable Long reviewId,

        @PathVariable Long imageId

    ) {

        reviewImageService.deleteImage(
            getUserId(jwt),
            reviewId,
            imageId
        );
    }

    // ==========================================
    // JWT USER ID
    // ==========================================

    private Long getUserId(Jwt jwt) {

        return Long.valueOf(jwt.getSubject());
    }
}