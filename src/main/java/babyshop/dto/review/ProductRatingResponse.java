package babyshop.dto.review;

import java.math.BigDecimal;
import java.util.Map;

public record ProductRatingResponse(

    Long productId,

    BigDecimal averageRating,

    long totalReviews,

    Map<Integer, Long> ratingDistribution

) {}