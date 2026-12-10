package babyshop.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.review.ReviewVoteResponse;

import babyshop.entity.ProductReview;
import babyshop.entity.ReviewVote;
import babyshop.entity.User;

import babyshop.enums.ProductStatus;
import babyshop.enums.ReviewStatus;

import babyshop.exception.ApiException;

import babyshop.repository.ReviewVoteRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReviewVoteService {

    private final ReviewVoteRepository voteRepository;
    private final ReviewAccessService reviewAccessService;

    @Transactional
    public ReviewVoteResponse saveVote(
        Long userId,
        Long reviewId,
        Boolean helpful
    ) {

        User user =
            reviewAccessService.lockActiveCustomer(userId);

        ProductReview review =
            reviewAccessService.lockReview(reviewId);

        validateVotableReview(review);

        if (review.getUser().getId().equals(userId)) {

            throw new ApiException(
                HttpStatus.CONFLICT,
                "SELF_REVIEW_VOTE",
                "Kendi yorumunuza oy veremezsiniz."
            );
        }

        if (helpful == null) {

            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_REVIEW_VOTE",
                "Oy degeri zorunludur."
            );
        }

        ReviewVote vote = voteRepository
            .findByReviewIdAndUserId(reviewId, userId)
            .orElseGet(ReviewVote::new);

        if (
            vote.getId() != null
            && vote.isHelpful() == helpful
        ) {

            return buildResponse(reviewId, helpful);
        }

        vote.setReview(review);
        vote.setUser(user);
        vote.setHelpful(helpful);

        voteRepository.saveAndFlush(vote);

        return buildResponse(reviewId, helpful);
    }

    @Transactional
    public ReviewVoteResponse deleteVote(
        Long userId,
        Long reviewId
    ) {

        reviewAccessService.lockActiveCustomer(userId);

        ProductReview review =
            reviewAccessService.lockReview(reviewId);

        validateVotableReview(review);

        voteRepository
            .findByReviewIdAndUserId(reviewId, userId)
            .ifPresent(voteRepository::delete);

        voteRepository.flush();

        return buildResponse(reviewId, null);
    }

    @Transactional(readOnly = true)
    public ReviewVoteResponse getMyVote(
        Long userId,
        Long reviewId
    ) {

        reviewAccessService.requireActiveCustomer(userId);

        ProductReview review =
            reviewAccessService.requirePublishedReview(reviewId);

        validateVotableReview(review);

        Boolean myVote = voteRepository
            .findByReviewIdAndUserId(reviewId, userId)
            .map(ReviewVote::isHelpful)
            .orElse(null);

        return buildResponse(reviewId, myVote);
    }

    private ReviewVoteResponse buildResponse(
        Long reviewId,
        Boolean myVote
    ) {

        long helpfulCount =
            voteRepository.countByReviewIdAndHelpfulTrue(
                reviewId
            );

        long unhelpfulCount =
            voteRepository.countByReviewIdAndHelpfulFalse(
                reviewId
            );

        return new ReviewVoteResponse(
            reviewId,
            helpfulCount,
            unhelpfulCount,
            myVote
        );
    }

    private void validateVotableReview(
        ProductReview review
    ) {

        if (
            review.getStatus() != ReviewStatus.APPROVED
            || review.getProduct().getStatus()
                != ProductStatus.ACTIVE
        ) {

            throw new ApiException(
                HttpStatus.NOT_FOUND,
                "REVIEW_NOT_FOUND",
                "Yorum bulunamadi."
            );
        }
    }
}