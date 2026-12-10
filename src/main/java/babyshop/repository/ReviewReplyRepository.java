package babyshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import babyshop.entity.ReviewReply;

public interface ReviewReplyRepository
        extends JpaRepository<ReviewReply, Long> {

    Optional<ReviewReply> findByReviewId(
        Long reviewId
    );

    Optional<ReviewReply> findByReviewIdAndActiveTrue(
        Long reviewId
    );

    List<ReviewReply> findByReviewIdInAndActiveTrue(
        List<Long> reviewIds
    );

    boolean existsByReviewId(Long reviewId);

    long countByActiveTrue();

    long countByAdminId(Long adminId);

    void deleteByReviewId(Long reviewId);
}