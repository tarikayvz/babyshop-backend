package babyshop.controller;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import babyshop.dto.review.ReviewReplyRequest;
import babyshop.dto.review.ReviewReplyResponse;

import babyshop.service.ReviewReplyService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/reviews/{reviewId}/reply")
@RequiredArgsConstructor
public class AdminReviewReplyController {

    private final ReviewReplyService replyService;

    @PutMapping
    public ReviewReplyResponse saveReply(

        @AuthenticationPrincipal Jwt jwt,

        @PathVariable Long reviewId,

        @Valid @RequestBody ReviewReplyRequest request

    ) {

        return replyService.saveReply(
            getUserId(jwt),
            reviewId,
            request.message()
        );
    }

    @GetMapping
    public ReviewReplyResponse getReply(

        @AuthenticationPrincipal Jwt jwt,

        @PathVariable Long reviewId

    ) {

        return replyService.getReply(
            getUserId(jwt),
            reviewId
        );
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteReply(

        @AuthenticationPrincipal Jwt jwt,

        @PathVariable Long reviewId

    ) {

        replyService.deleteReply(
            getUserId(jwt),
            reviewId
        );
    }

    private Long getUserId(Jwt jwt) {

        return Long.valueOf(jwt.getSubject());
    }
}