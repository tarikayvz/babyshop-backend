package babyshop.dto.review;

public record ReviewVoteResponse(

    Long reviewId,

    long helpfulCount,

    long unhelpfulCount,

    Boolean myVote

) {}