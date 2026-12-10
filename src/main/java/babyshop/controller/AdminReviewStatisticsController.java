package babyshop.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.review.ReviewStatisticsResponse;

import babyshop.service.ReviewStatisticsService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/reviews/statistics")
@RequiredArgsConstructor
public class AdminReviewStatisticsController {

    private final ReviewStatisticsService statisticsService;

    @GetMapping
    public ReviewStatisticsResponse getStatistics(

        @AuthenticationPrincipal Jwt jwt

    ) {

        return statisticsService.getStatistics(
            Long.valueOf(jwt.getSubject())
        );
    }
}