package babyshop.controller;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.common.PageResponse;

import babyshop.dto.giftbox.GiftBoxFilterRequest;
import babyshop.dto.giftbox.GiftBoxResponse;

import babyshop.service.PublicGiftBoxService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/gift-boxes")
@RequiredArgsConstructor
public class GiftBoxController {

    private final PublicGiftBoxService giftBoxService;

    // ==========================================
    // GET GIFT BOXES
    // ==========================================

    @GetMapping
    public PageResponse<GiftBoxResponse> getGiftBoxes(

            @Valid @ModelAttribute
            GiftBoxFilterRequest filter) {

        return giftBoxService.getGiftBoxes(filter);
    }

    // ==========================================
    // GET BY SLUG
    // ==========================================

    @GetMapping("/{slug}")
    public GiftBoxResponse getBySlug(

            @PathVariable String slug) {

        return giftBoxService.getBySlug(slug);
    }
}