package babyshop.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;

import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import babyshop.dto.common.PageResponse;
import babyshop.dto.inventory.*;

import babyshop.enums.StockMovementType;

import babyshop.service.InventoryService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/inventory")
@RequiredArgsConstructor
public class AdminInventoryController {

    private final InventoryService inventoryService;

    // ==========================================
    // UPDATE STOCK
    // ==========================================

    @PatchMapping("/products/{productId}/stock")
    public StockResponse updateStock(

            @PathVariable Long productId,

            @Valid @RequestBody
            StockUpdateRequest request,

            @AuthenticationPrincipal Jwt jwt) {

        Long adminId = Long.valueOf(
                jwt.getSubject()
        );

        return inventoryService.updateStock(

                productId,

                request,

                adminId
        );
    }

    // ==========================================
    // GET STOCK
    // ==========================================

    @GetMapping("/products/{productId}/stock")
    public StockResponse getStock(

            @PathVariable Long productId,

            @RequestParam(required = false)
            Long variantId) {

        return inventoryService.getStock(

                productId,

                variantId
        );
    }

    // ==========================================
    // PRODUCT MOVEMENTS
    // ==========================================

    @GetMapping("/products/{productId}/movements")
    public PageResponse<StockMovementResponse> getMovements(

            @PathVariable Long productId,

            @RequestParam(required = false)
            Long variantId,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size) {

        return inventoryService.getMovements(

                productId,

                variantId,

                page,

                size
        );
    }

    // ==========================================
    // ALL MOVEMENTS
    // ==========================================

    @GetMapping("/movements")
    public PageResponse<StockMovementResponse>
            getAllMovements(

                @RequestParam(required = false)
                StockMovementType movementType,

                @RequestParam(defaultValue = "0")
                int page,

                @RequestParam(defaultValue = "20")
                int size) {

        return inventoryService.getAllMovements(

                movementType,

                page,

                size
        );
    }

    // ==========================================
    // LOW STOCK
    // ==========================================

    @GetMapping("/low-stock")
    public List<LowStockResponse> getLowStock(

            @RequestParam(defaultValue = "5")
            int threshold) {

        return inventoryService.getLowStock(
                threshold
        );
    }
}