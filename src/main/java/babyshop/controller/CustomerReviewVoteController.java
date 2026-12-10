package babyshop.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import babyshop.dto.review.ReviewVoteRequest;
import babyshop.dto.review.ReviewVoteResponse;

import babyshop.service.ReviewVoteService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/reviews/{reviewId}/vote")
@RequiredArgsConstructor
public class CustomerReviewVoteController {

    private final ReviewVoteService voteService;

    @PutMapping
    public ReviewVoteResponse saveVote(

        @AuthenticationPrincipal Jwt jwt,

        @PathVariable Long reviewId,

        @Valid @RequestBody ReviewVoteRequest request

    ) {

        return voteService.saveVote(
            getUserId(jwt),
            reviewId,
            request.helpful()
        );
    }

    @GetMapping
    public ReviewVoteResponse getMyVote(

        @AuthenticationPrincipal Jwt jwt,

        @PathVariable Long reviewId

    ) {

        return voteService.getMyVote(
            getUserId(jwt),
            reviewId
        );
    }

    @DeleteMapping
    public ReviewVoteResponse deleteVote(

        @AuthenticationPrincipal Jwt jwt,

        @PathVariable Long reviewId

    ) {

        return voteService.deleteVote(
            getUserId(jwt),
            reviewId
        );
    }

    private Long getUserId(Jwt jwt) {

        return Long.valueOf(jwt.getSubject());
    }
}