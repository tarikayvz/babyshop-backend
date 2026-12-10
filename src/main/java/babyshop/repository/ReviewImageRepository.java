package babyshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import babyshop.entity.ReviewImage;

public interface ReviewImageRepository
        extends JpaRepository<ReviewImage, Long> {

    List<ReviewImage> findByReviewIdOrderBySortOrderAscIdAsc(
        Long reviewId
    );

    List<ReviewImage> findByReviewIdInOrderBySortOrderAscIdAsc(
        List<Long> reviewIds
    );

    Optional<ReviewImage> findByIdAndReviewId(
        Long id,
        Long reviewId
    );

    long countByReviewId(Long reviewId);

    boolean existsByReviewIdAndImageUrl(
        Long reviewId,
        String imageUrl
    );

    void deleteByReviewId(Long reviewId);
    
    Optional<ReviewImage> findByImageUrl(
    	    String imageUrl
    	);

    	boolean existsByImageUrl(
    	    String imageUrl
    	);
}