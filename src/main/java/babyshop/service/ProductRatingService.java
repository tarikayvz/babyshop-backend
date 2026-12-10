package babyshop.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.review.ProductRatingResponse;

import babyshop.entity.Product;

import babyshop.enums.ProductStatus;
import babyshop.enums.ReviewStatus;

import babyshop.exception.ApiException;

import babyshop.repository.ProductRepository;
import babyshop.repository.ProductReviewRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductRatingService {

    private final ProductRepository productRepository;

    private final ProductReviewRepository reviewRepository;

    public ProductRatingResponse getProductRating(
        Long productId
    ) {

        requireActiveProduct(productId);

        List<Object[]> rows =
            reviewRepository.findRatingDistribution(
                productId,
                ReviewStatus.APPROVED
            );

        Map<Integer, Long> distribution =
            new LinkedHashMap<>();

        for (int rating = 5; rating >= 1; rating--) {
            distribution.put(rating, 0L);
        }

        long totalReviews = 0L;

        long totalRating = 0L;

        for (Object[] row : rows) {

            int rating = ((Number) row[0]).intValue();

            long count = ((Number) row[1]).longValue();

            distribution.put(rating, count);

            totalReviews += count;

            totalRating += rating * count;
        }

        BigDecimal averageRating =
            BigDecimal.ZERO.setScale(2);

        if (totalReviews > 0) {

            averageRating = BigDecimal
                .valueOf(totalRating)
                .divide(
                    BigDecimal.valueOf(totalReviews),
                    2,
                    RoundingMode.HALF_UP
                );
        }

        return new ProductRatingResponse(
            productId,
            averageRating,
            totalReviews,
            distribution
        );
    }

    private void requireActiveProduct(Long productId) {

        Product product = productRepository
            .findById(productId)
            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "PRODUCT_NOT_FOUND",
                "Urun bulunamadi."
            ));

        if (product.getStatus() != ProductStatus.ACTIVE) {

            throw new ApiException(
                HttpStatus.NOT_FOUND,
                "PRODUCT_NOT_FOUND",
                "Urun bulunamadi."
            );
        }
    }
}