package babyshop.service;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.review.CustomerReviewResponse;
import babyshop.dto.review.AdminReviewResponse;
import babyshop.dto.review.ReviewResponse;

import babyshop.entity.ProductReview;
import babyshop.entity.ReviewImage;
import babyshop.entity.ReviewReply;
import babyshop.entity.ReviewVote;

import babyshop.mapper.ProductReviewMapper;

import babyshop.repository.ReviewImageRepository;
import babyshop.repository.ReviewReplyRepository;
import babyshop.repository.ReviewVoteRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewQueryService {

    private final ReviewImageRepository imageRepository;

    private final ReviewReplyRepository replyRepository;

    private final ReviewVoteRepository voteRepository;

    private final ProductReviewMapper reviewMapper;

    // ==========================================
    // CUSTOMER DETAIL
    // ==========================================

    public CustomerReviewResponse toCustomerResponse(
        ProductReview review
    ) {

        Long reviewId = review.getId();

        return reviewMapper.toCustomerResponse(

            review,

            imageRepository
                .findByReviewIdOrderBySortOrderAscIdAsc(
                    reviewId
                ),

            replyRepository
                .findByReviewIdAndActiveTrue(reviewId)
                .orElse(null),

            voteRepository
                .countByReviewIdAndHelpfulTrue(reviewId),

            voteRepository
                .countByReviewIdAndHelpfulFalse(reviewId)
        );
    }

    // ==========================================
    // ADMIN DETAIL
    // ==========================================

    public AdminReviewResponse toAdminResponse(
        ProductReview review
    ) {

        Long reviewId = review.getId();

        return reviewMapper.toAdminResponse(

            review,

            imageRepository
                .findByReviewIdOrderBySortOrderAscIdAsc(
                    reviewId
                ),

            replyRepository
                .findByReviewIdAndActiveTrue(reviewId)
                .orElse(null),

            voteRepository
                .countByReviewIdAndHelpfulTrue(reviewId),

            voteRepository
                .countByReviewIdAndHelpfulFalse(reviewId)
        );
    }

    // ==========================================
    // CUSTOMER PAGE
    // ==========================================

    public Page<CustomerReviewResponse> toCustomerPage(
        Page<ProductReview> reviews
    ) {

        ReviewBatchData data =
            loadBatchData(reviews.getContent());

        return reviews.map(review -> {

            Long id = review.getId();

            return reviewMapper.toCustomerResponse(

                review,

                data.images()
                    .getOrDefault(id, List.of()),

                data.replies().get(id),

                data.helpfulCounts()
                    .getOrDefault(id, 0L),

                data.unhelpfulCounts()
                    .getOrDefault(id, 0L)
            );
        });
    }

    // ==========================================
    // ADMIN PAGE
    // ==========================================

    public Page<AdminReviewResponse> toAdminPage(
        Page<ProductReview> reviews
    ) {

        ReviewBatchData data =
            loadBatchData(reviews.getContent());

        return reviews.map(review -> {

            Long id = review.getId();

            return reviewMapper.toAdminResponse(

                review,

                data.images()
                    .getOrDefault(id, List.of()),

                data.replies().get(id),

                data.helpfulCounts()
                    .getOrDefault(id, 0L),

                data.unhelpfulCounts()
                    .getOrDefault(id, 0L)
            );
        });
    }

    // ==========================================
    // PUBLIC PAGE
    // ==========================================

    public Page<ReviewResponse> toPublicPage(
        Page<ProductReview> reviews,
        Long currentUserId
    ) {

        if (reviews.getContent().stream()
                .anyMatch(review -> !review.isPublished())) {

            throw new IllegalStateException(
                "Public review page contains unpublished reviews."
            );
        }

        ReviewBatchData data =
            loadBatchData(reviews.getContent());

        Map<Long, Boolean> myVotes = new HashMap<>();

        if (currentUserId != null
                && !reviews.isEmpty()) {

            List<Long> reviewIds = reviews.getContent()

                .stream()

                .map(ProductReview::getId)

                .toList();

            List<ReviewVote> votes = voteRepository

                .findByUserIdAndReviewIdIn(
                    currentUserId,
                    reviewIds
                );

            for (ReviewVote vote : votes) {

                myVotes.put(
                    vote.getReview().getId(),
                    vote.isHelpful()
                );
            }
        }

        return reviews.map(review -> {

            Long id = review.getId();

            return reviewMapper.toResponse(

                review,

                data.images()
                    .getOrDefault(id, List.of()),

                data.replies().get(id),

                data.helpfulCounts()
                    .getOrDefault(id, 0L),

                data.unhelpfulCounts()
                    .getOrDefault(id, 0L),

                myVotes.get(id)
            );
        });
    }

    // ==========================================
    // BATCH DATA LOADING
    // ==========================================

    private ReviewBatchData loadBatchData(
        List<ProductReview> reviews
    ) {

        if (reviews.isEmpty()) {

            return new ReviewBatchData(
                Map.of(),
                Map.of(),
                Map.of(),
                Map.of()
            );
        }

        List<Long> reviewIds = reviews.stream()

            .map(ProductReview::getId)

            .toList();

        Map<Long, List<ReviewImage>> images =
            imageRepository

                .findByReviewIdInOrderBySortOrderAscIdAsc(
                    reviewIds
                )

                .stream()

                .collect(Collectors.groupingBy(
                    image -> image.getReview().getId()
                ));

        Map<Long, ReviewReply> replies =
            replyRepository

                .findByReviewIdInAndActiveTrue(
                    reviewIds
                )

                .stream()

                .collect(Collectors.toMap(

                    reply -> reply.getReview().getId(),

                    reply -> reply
                ));

        Map<Long, Long> helpfulCounts = toCountMap(

            voteRepository
                .countHelpfulVotesGroupedByReview(
                    reviewIds
                )
        );

        Map<Long, Long> unhelpfulCounts = toCountMap(

            voteRepository
                .countUnhelpfulVotesGroupedByReview(
                    reviewIds
                )
        );

        return new ReviewBatchData(

            images,

            replies,

            helpfulCounts,

            unhelpfulCounts
        );
    }

    private Map<Long, Long> toCountMap(
        List<Object[]> rows
    ) {

        Map<Long, Long> result = new HashMap<>();

        for (Object[] row : rows) {

            Long reviewId =
                ((Number) row[0]).longValue();

            Long count =
                ((Number) row[1]).longValue();

            result.put(reviewId, count);
        }

        return result;
    }

    private record ReviewBatchData(

        Map<Long, List<ReviewImage>> images,

        Map<Long, ReviewReply> replies,

        Map<Long, Long> helpfulCounts,

        Map<Long, Long> unhelpfulCounts

    ) {}
}