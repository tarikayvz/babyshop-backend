package babyshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import babyshop.entity.Favorite;

public interface FavoriteRepository
        extends JpaRepository<Favorite, Long> {

    Optional<Favorite> findByUserIdAndProductId(
        Long userId,
        Long productId
    );

    boolean existsByUserIdAndProductId(
        Long userId,
        Long productId
    );

    Page<Favorite> findByUserId(
        Long userId,
        Pageable pageable
    );

    long countByUserId(Long userId);

    long countByProductId(Long productId);

    void deleteByUserIdAndProductId(
        Long userId,
        Long productId
    );

    void deleteByUserId(Long userId);

    @Query("""
        SELECT f.product.id
        FROM Favorite f
        WHERE f.user.id = :userId
        """)
    List<Long> findProductIdsByUserId(
        @Param("userId") Long userId
    );

    @Query("""
        SELECT COUNT(DISTINCT f.user.id)
        FROM Favorite f
        """)
    long countDistinctUsers();

    @Query("""
        SELECT COUNT(DISTINCT f.product.id)
        FROM Favorite f
        """)
    long countDistinctProducts();

    @Query("""
        SELECT f.product.id,
               f.product.name,
               COUNT(f.id)
        FROM Favorite f
        GROUP BY f.product.id, f.product.name
        ORDER BY COUNT(f.id) DESC, f.product.id ASC
        """)
    List<Object[]> findMostFavoritedProducts(
        Pageable pageable
    );
}