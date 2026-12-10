package babyshop.dto.favorite;

public record FavoriteStatusResponse(

    Long productId,

    boolean favorited,

    long favoriteCount

) {}