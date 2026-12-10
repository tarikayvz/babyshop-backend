package babyshop.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.util.EnumMap;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.review.ReviewStatisticsResponse;

import babyshop.enums.ReviewStatus;

import babyshop.repository.ProductReviewRepository;
import babyshop.repository.ReviewReplyRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewStatisticsService {

    private final ProductReviewRepository reviewRepository;

    private final ReviewReplyRepository replyRepository;

    private final ReviewAccessService reviewAccessService;

    public ReviewStatisticsResponse getStatistics(
        Long adminId
    ) {

        reviewAccessService.requireActiveAdmin(adminId);

        Map<ReviewStatus, Long> distribution =
            new EnumMap<>(ReviewStatus.class);

        for (ReviewStatus status : ReviewStatus.values()) {

            distribution.put(status, 0L);
        }

        for (
            Object[] row :
            reviewRepository.countGroupedByStatus()
        ) {

            ReviewStatus status =
                (ReviewStatus) row[0];

            long count =
                ((Number) row[1]).longValue();

            distribution.put(status, count);
        }

        long totalReviews = distribution
            .values()
            .stream()
            .mapToLong(Long::longValue)
            .sum();

        Double average = reviewRepository
            .calculateGlobalAverageRating(
                ReviewStatus.APPROVED
            );

        BigDecimal averageRating = BigDecimal
            .valueOf(average == null ? 0.0 : average)
            .setScale(2, RoundingMode.HALF_UP);

        return new ReviewStatisticsResponse(

            totalReviews,

            distribution.get(ReviewStatus.PENDING),

            distribution.get(ReviewStatus.APPROVED),

            distribution.get(ReviewStatus.REJECTED),

            distribution.get(ReviewStatus.HIDDEN),

            distribution.get(ReviewStatus.DELETED),

            replyRepository.countByActiveTrue(),

            averageRating,

            distribution
        );
    }
}