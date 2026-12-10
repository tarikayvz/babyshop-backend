package babyshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;

import babyshop.entity.ReviewVote;

public interface ReviewVoteRepository
        extends JpaRepository<ReviewVote, Long> {

    Optional<ReviewVote> findByReviewIdAndUserId(
        Long reviewId,
        Long userId
    );

    boolean existsByReviewIdAndUserId(
        Long reviewId,
        Long userId
    );

    long countByReviewId(Long reviewId);

    long countByReviewIdAndHelpfulTrue(
        Long reviewId
    );

    long countByReviewIdAndHelpfulFalse(
        Long reviewId
    );

    List<ReviewVote> findByUserIdAndReviewIdIn(
        Long userId,
        List<Long> reviewIds
    );

    @Query("""
        SELECT v.review.id, COUNT(v)
        FROM ReviewVote v
        WHERE v.review.id IN :reviewIds
        AND v.helpful = true
        GROUP BY v.review.id
        """)
    List<Object[]> countHelpfulVotesGroupedByReview(
        @Param("reviewIds") List<Long> reviewIds
    );

    @Query("""
        SELECT v.review.id, COUNT(v)
        FROM ReviewVote v
        WHERE v.review.id IN :reviewIds
        AND v.helpful = false
        GROUP BY v.review.id
        """)
    List<Object[]> countUnhelpfulVotesGroupedByReview(
        @Param("reviewIds") List<Long> reviewIds
    );

    void deleteByReviewIdAndUserId(
        Long reviewId,
        Long userId
    );

    void deleteByReviewId(Long reviewId);
}