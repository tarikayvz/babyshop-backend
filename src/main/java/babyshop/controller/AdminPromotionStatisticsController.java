package babyshop.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import babyshop.dto.common.PageResponse;

import babyshop.dto.promotion.PromotionStatisticsResponse;
import babyshop.dto.promotion.PromotionUsageResponse;

import babyshop.enums.PromotionUsageStatus;

import babyshop.service.PromotionStatisticsService;
import babyshop.service.PromotionUsageQueryService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/promotions")
@RequiredArgsConstructor
public class AdminPromotionStatisticsController {

    private final PromotionStatisticsService statisticsService;

    private final PromotionUsageQueryService usageQueryService;

    @GetMapping("/statistics")
    public PromotionStatisticsResponse getStatistics() {

        return statisticsService.getStatistics();
    }

    @GetMapping("/{promotionId}/usages")
    public PageResponse<PromotionUsageResponse> getUsages(

            @PathVariable Long promotionId,

            @RequestParam(required = false)
            PromotionUsageStatus status,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size) {

        return usageQueryService.getUsages(
            promotionId,
            status,
            page,
            size
        );
    }

    @GetMapping("/usages/order/{orderId}")
    public PromotionUsageResponse getOrderUsage(

            @PathVariable Long orderId) {

        return usageQueryService.getOrderUsage(orderId);
    }
}