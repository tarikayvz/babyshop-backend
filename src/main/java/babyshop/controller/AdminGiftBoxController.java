package babyshop.controller;

import java.util.List;

import org.springframework.http.HttpStatus;

import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import babyshop.dto.common.PageResponse;
import babyshop.dto.giftbox.*;

import babyshop.enums.GiftBoxStatus;

import babyshop.service.GiftBoxService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/gift-boxes")
@RequiredArgsConstructor
public class AdminGiftBoxController {

    private final GiftBoxService giftBoxService;

    // ==========================================
    // CREATE
    // ==========================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GiftBoxResponse create(

            @Valid @RequestBody
            GiftBoxRequest request) {

        return giftBoxService.create(request);
    }

    // ==========================================
    // GET ALL
    // ==========================================

    @GetMapping
    public PageResponse<GiftBoxResponse> getAll(

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size) {

        return giftBoxService.getAll(page, size);
    }

    // ==========================================
    // GET BY ID
    // ==========================================

    @GetMapping("/{giftBoxId}")
    public GiftBoxResponse getById(

            @PathVariable Long giftBoxId) {

        return giftBoxService.getById(giftBoxId);
    }

    // ==========================================
    // UPDATE
    // ==========================================

    @PutMapping("/{giftBoxId}")
    public GiftBoxResponse update(

            @PathVariable Long giftBoxId,

            @Valid @RequestBody
            GiftBoxRequest request) {

        return giftBoxService.update(

                giftBoxId,

                request
        );
    }

    // ==========================================
    // ADD ITEM
    // ==========================================

    @PostMapping("/{giftBoxId}/items")
    @ResponseStatus(HttpStatus.CREATED)
    public GiftBoxItemResponse addItem(

            @PathVariable Long giftBoxId,

            @Valid @RequestBody
            GiftBoxItemRequest request) {

        return giftBoxService.addItem(

                giftBoxId,

                request
        );
    }

    // ==========================================
    // GET ITEMS
    // ==========================================

    @GetMapping("/{giftBoxId}/items")
    public List<GiftBoxItemResponse> getItems(

            @PathVariable Long giftBoxId) {

        return giftBoxService.getItems(giftBoxId);
    }

    // ==========================================
    // UPDATE ITEM
    // ==========================================

    @PutMapping("/{giftBoxId}/items/{itemId}")
    public GiftBoxItemResponse updateItem(

            @PathVariable Long giftBoxId,

            @PathVariable Long itemId,

            @Valid @RequestBody
            GiftBoxItemUpdateRequest request) {

        return giftBoxService.updateItem(

                giftBoxId,

                itemId,

                request
        );
    }

    // ==========================================
    // REMOVE ITEM
    // ==========================================

    @DeleteMapping("/{giftBoxId}/items/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeItem(

            @PathVariable Long giftBoxId,

            @PathVariable Long itemId) {

        giftBoxService.removeItem(

                giftBoxId,

                itemId
        );
    }

    // ==========================================
    // PUBLISH
    // ==========================================

    @PatchMapping("/{giftBoxId}/publish")
    public GiftBoxResponse publish(

            @PathVariable Long giftBoxId) {

        return giftBoxService.changeStatus(

                giftBoxId,

                GiftBoxStatus.ACTIVE
        );
    }

    // ==========================================
    // DRAFT
    // ==========================================

    @PatchMapping("/{giftBoxId}/draft")
    public GiftBoxResponse draft(

            @PathVariable Long giftBoxId) {

        return giftBoxService.changeStatus(

                giftBoxId,

                GiftBoxStatus.DRAFT
        );
    }

    // ==========================================
    // ARCHIVE
    // ==========================================

    @PatchMapping("/{giftBoxId}/archive")
    public GiftBoxResponse archive(

            @PathVariable Long giftBoxId) {

        return giftBoxService.changeStatus(

                giftBoxId,

                GiftBoxStatus.ARCHIVED
        );
    }
}