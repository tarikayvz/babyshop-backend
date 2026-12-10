package babyshop.controller;

import java.util.List;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.common.PageResponse;

import babyshop.dto.favorite.FavoriteResponse;
import babyshop.dto.favorite.FavoriteStatusResponse;
import babyshop.dto.favorite.FavoriteCountResponse;

import babyshop.service.FavoriteService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/favorites")
@RequiredArgsConstructor
public class CustomerFavoriteController {

    private final FavoriteService favoriteService;

    @PutMapping("/{productId}")
    public FavoriteResponse addFavorite(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long productId) {

        return favoriteService.addFavorite(
            getUserId(jwt),
            productId
        );
    }

    @DeleteMapping("/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFavorite(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long productId) {

        favoriteService.removeFavorite(
            getUserId(jwt),
            productId
        );
    }

    @GetMapping
    public PageResponse<FavoriteResponse> getFavorites(

            @AuthenticationPrincipal Jwt jwt,

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "20") int size) {

        return favoriteService.getFavorites(
            getUserId(jwt),
            page,
            size
        );
    }

    @GetMapping("/{productId}/status")
    public FavoriteStatusResponse getStatus(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long productId) {

        return favoriteService.getStatus(
            getUserId(jwt),
            productId
        );
    }

    @GetMapping("/count")
    public FavoriteCountResponse getCount(

            @AuthenticationPrincipal Jwt jwt) {

        return favoriteService.getCount(
            getUserId(jwt)
        );
    }

    @GetMapping("/product-ids")
    public List<Long> getProductIds(

            @AuthenticationPrincipal Jwt jwt) {

        return favoriteService.getProductIds(
            getUserId(jwt)
        );
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clearFavorites(

            @AuthenticationPrincipal Jwt jwt) {

        favoriteService.clearFavorites(
            getUserId(jwt)
        );
    }

    private Long getUserId(Jwt jwt) {

        return Long.valueOf(jwt.getSubject());
    }
}