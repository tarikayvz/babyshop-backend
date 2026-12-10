package babyshop.controller;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.favorite.FavoriteStatisticsResponse;

import babyshop.service.FavoriteStatisticsService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/favorites")
@RequiredArgsConstructor
public class AdminFavoriteController {

    private final FavoriteStatisticsService statisticsService;

    @GetMapping("/statistics")
    public FavoriteStatisticsResponse getStatistics(

            @RequestParam(defaultValue = "10")
            int limit) {

        return statisticsService.getStatistics(limit);
    }
}