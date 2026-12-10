package babyshop.dto.review;

import java.math.BigDecimal;
import java.util.Map;

import babyshop.enums.ReviewStatus;

public record ReviewStatisticsResponse(

    long totalReviews,

    long pendingReviews,

    long approvedReviews,

    long rejectedReviews,

    long hiddenReviews,

    long deletedReviews,

    long totalReplies,

    BigDecimal averageRating,

    Map<ReviewStatus, Long> statusDistribution

) {}