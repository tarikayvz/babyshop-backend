package babyshop.dto.favorite;

public record FavoriteProductStatisticsResponse(

    Long productId,

    String productName,

    long favoriteCount

) {}