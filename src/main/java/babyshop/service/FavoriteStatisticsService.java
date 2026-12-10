package babyshop.service;

import java.util.List;

import org.springframework.data.domain.PageRequest;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.favorite.FavoriteStatisticsResponse;
import babyshop.dto.favorite.FavoriteProductStatisticsResponse;

import babyshop.exception.ApiException;

import babyshop.repository.FavoriteRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FavoriteStatisticsService {

    private final FavoriteRepository favoriteRepository;

    @Transactional(
        readOnly = true,
        isolation = Isolation.REPEATABLE_READ
    )
    public FavoriteStatisticsResponse getStatistics(int limit) {

        if (limit < 1 || limit > 100) {

            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_LIMIT",
                "Limit 1 ile 100 arasinda olmalidir"
            );
        }

        List<FavoriteProductStatisticsResponse> topProducts =
            favoriteRepository
                .findMostFavoritedProducts(
                    PageRequest.of(0, limit)
                )
                .stream()
                .map(row ->
                    new FavoriteProductStatisticsResponse(

                        ((Number) row[0]).longValue(),

                        (String) row[1],

                        ((Number) row[2]).longValue()
                    )
                )
                .toList();

        return new FavoriteStatisticsResponse(

            favoriteRepository.count(),

            favoriteRepository.countDistinctUsers(),

            favoriteRepository.countDistinctProducts(),

            topProducts
        );
    }
}