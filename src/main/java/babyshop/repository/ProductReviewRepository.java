package babyshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;

import babyshop.entity.ProductReview;
import babyshop.enums.ReviewStatus;

import jakarta.persistence.LockModeType;



public interface ProductReviewRepository
        extends JpaRepository<ProductReview, Long>,
                JpaSpecificationExecutor<ProductReview> {

    // ==========================================
    // CUSTOMER QUERIES
    // ==========================================

    Optional<ProductReview> findByUserIdAndProductId(
        Long userId,
        Long productId
    );

    Optional<ProductReview> findByIdAndUserId(
        Long id,
        Long userId
    );

    boolean existsByUserIdAndProductId(
        Long userId,
        Long productId
    );

    Page<ProductReview> findByUserId(
        Long userId,
        Pageable pageable
    );

    Page<ProductReview> findByUserIdAndStatus(
        Long userId,
        ReviewStatus status,
        Pageable pageable
    );

    Page<ProductReview> findByUserIdAndStatusNot(
        Long userId,
        ReviewStatus status,
        Pageable pageable
    );

    // ==========================================
    // PUBLIC PRODUCT REVIEWS
    // ==========================================

    Page<ProductReview> findByProductIdAndStatus(
        Long productId,
        ReviewStatus status,
        Pageable pageable
    );

    Page<ProductReview> findByProductIdAndStatusAndRating(
        Long productId,
        ReviewStatus status,
        int rating,
        Pageable pageable
    );

    // ==========================================
    // ADMIN QUERIES
    // ==========================================

    Page<ProductReview> findByStatus(
        ReviewStatus status,
        Pageable pageable
    );

    Page<ProductReview> findByProductId(
        Long productId,
        Pageable pageable
    );

    long countByStatus(ReviewStatus status);

    long countByProductIdAndStatus(
        Long productId,
        ReviewStatus status
    );

    // ==========================================
    // RATING STATISTICS
    // ==========================================

    @Query("""
        SELECT COALESCE(AVG(r.rating), 0)
        FROM ProductReview r
        WHERE r.product.id = :productId
        AND r.status = :status
        """)
    Double calculateAverageRating(
        @Param("productId") Long productId,
        @Param("status") ReviewStatus status
    );

    @Query("""
        SELECT r.rating, COUNT(r)
        FROM ProductReview r
        WHERE r.product.id = :productId
        AND r.status = :status
        GROUP BY r.rating
        ORDER BY r.rating DESC
        """)
    List<Object[]> countGroupedByRating(
        @Param("productId") Long productId,
        @Param("status") ReviewStatus status
    );

    @Query("""
        SELECT r.status, COUNT(r)
        FROM ProductReview r
        GROUP BY r.status
        """)
    List<Object[]> countGroupedByStatus();

    // ==========================================
    // PESSIMISTIC LOCKING
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r
        FROM ProductReview r
        WHERE r.id = :id
        """)
    Optional<ProductReview> findByIdForUpdate(
        @Param("id") Long id
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r
        FROM ProductReview r
        WHERE r.id = :id
        AND r.user.id = :userId
        """)
    Optional<ProductReview> findByIdAndUserIdForUpdate(
        @Param("id") Long id,
        @Param("userId") Long userId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r
        FROM ProductReview r
        WHERE r.user.id = :userId
        AND r.product.id = :productId
        """)
    Optional<ProductReview> findByUserIdAndProductIdForUpdate(
        @Param("userId") Long userId,
        @Param("productId") Long productId
    );
    
    @Query("""
    	    SELECT r
    	    FROM ProductReview r
    	    WHERE r.product.id = :productId
    	      AND r.status = :status
    	      AND (:rating IS NULL OR r.rating = :rating)
    	    ORDER BY (
    	        SELECT COUNT(v.id)
    	        FROM ReviewVote v
    	        WHERE v.review.id = r.id
    	          AND v.helpful = true
    	    ) DESC, r.publishedAt DESC, r.id DESC
    	    """)
    	Page<ProductReview> findMostHelpfulReviews(
    	    @Param("productId") Long productId,
    	    @Param("status") ReviewStatus status,
    	    @Param("rating") Integer rating,
    	    Pageable pageable
    	);
    
    @Query("""
    	    SELECT r.rating, COUNT(r.id)
    	    FROM ProductReview r
    	    WHERE r.product.id = :productId
    	      AND r.status = :status
    	    GROUP BY r.rating
    	    ORDER BY r.rating DESC
    	    """)
    	List<Object[]> findRatingDistribution(
    	    @Param("productId") Long productId,
    	    @Param("status") ReviewStatus status
    	);
    	@Query("""
    		    SELECT COALESCE(AVG(r.rating), 0)
    		    FROM ProductReview r
    		    WHERE r.status = :status
    		    """)
    		Double calculateGlobalAverageRating(
    		    @Param("status") ReviewStatus status
    		);
}