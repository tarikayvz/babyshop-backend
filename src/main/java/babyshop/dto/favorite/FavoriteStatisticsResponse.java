package babyshop.dto.favorite;

import java.util.List;

public record FavoriteStatisticsResponse(

    long totalFavorites,

    long uniqueCustomers,

    long uniqueProducts,

    List<FavoriteProductStatisticsResponse> topProducts

) {}