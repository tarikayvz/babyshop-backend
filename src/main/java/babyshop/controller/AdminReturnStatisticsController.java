package babyshop.controller;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.returns.ReturnStatisticsResponse;

import babyshop.exception.ApiException;

import babyshop.service.ReturnStatisticsService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/returns/statistics")
@RequiredArgsConstructor
public class AdminReturnStatisticsController {

    private final ReturnStatisticsService
            statisticsService;

    @GetMapping
    public ReturnStatisticsResponse getStatistics(

            @AuthenticationPrincipal Jwt jwt) {

        return statisticsService.getStatistics(

                getAdminId(jwt)
        );
    }

    private Long getAdminId(Jwt jwt) {

        try {

            if (jwt == null) {

                throw new IllegalArgumentException();
            }

            Long adminId =
                    Long.valueOf(jwt.getSubject());

            if (adminId <= 0) {

                throw new IllegalArgumentException();
            }

            return adminId;

        } catch (IllegalArgumentException exception) {

            throw new ApiException(

                    HttpStatus.UNAUTHORIZED,

                    "INVALID_AUTHENTICATED_USER",

                    "Gecersiz kullanici kimligi"
            );
        }
    }
}