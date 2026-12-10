package babyshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import babyshop.entity.ProductImage;

public interface ProductImageRepository
        extends JpaRepository<ProductImage, Long> {

    List<ProductImage>
        findByProductIdOrderBySortOrderAscIdAsc(
            Long productId
        );

    Optional<ProductImage> findByIdAndProductId(
            Long id,
            Long productId
    );

    Optional<ProductImage>
        findByProductIdAndPrimaryImageTrue(
            Long productId
        );

    long countByProductId(Long productId);

    @org.springframework.data.jpa.repository.Query(
        "SELECT e FROM ProductImage e WHERE e.product.id IN :ids ORDER BY e.sortOrder, e.id"
    )
    List<ProductImage> findForProductIds(
        @org.springframework.data.repository.query.Param("ids") List<Long> ids
    );
}