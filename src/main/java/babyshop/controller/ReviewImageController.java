package babyshop.controller;

import org.springframework.core.io.Resource;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation
    .AuthenticationPrincipal;

import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.service.ReviewImageAccessService;

import babyshop.service.ReviewImageAccessService
    .ImageContent;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/review-images")
@RequiredArgsConstructor
public class ReviewImageController {

    private final ReviewImageAccessService
        reviewImageAccessService;

    // ==========================================
    // VIEW REVIEW IMAGE
    // ==========================================

    @GetMapping("/{fileName}")
    public ResponseEntity<Resource> getImage(

        @PathVariable String fileName,

        @AuthenticationPrincipal Jwt jwt

    ) {

        Long currentUserId = jwt == null

            ? null

            : Long.valueOf(jwt.getSubject());

        ImageContent image =
            reviewImageAccessService.loadImage(
                fileName,
                currentUserId
            );

        return ResponseEntity.ok()

            .contentType(image.contentType())

            .cacheControl(CacheControl.noStore())

            .header(
                "X-Content-Type-Options",
                "nosniff"
            )

            .header(
                "Content-Disposition",
                "inline"
            )

            .body(image.resource());
    }
}