package babyshop.dto.review;

import jakarta.validation.constraints.NotNull;

public record ReviewVoteRequest(

    @NotNull
    Boolean helpful

) {}