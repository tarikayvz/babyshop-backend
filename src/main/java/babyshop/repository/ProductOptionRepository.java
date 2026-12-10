package babyshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import babyshop.entity.ProductOption;

public interface ProductOptionRepository
        extends JpaRepository<ProductOption, Long> {

    List<ProductOption>
        findByProductIdOrderBySortOrderAscIdAsc(
            Long productId
        );

    Optional<ProductOption> findByIdAndProductId(
            Long id,
            Long productId
    );

    boolean existsByProductIdAndNameIgnoreCase(
            Long productId,
            String name
    );

    boolean existsByProductIdAndNameIgnoreCaseAndIdNot(
            Long productId,
            String name,
            Long id
    );

    long countByProductId(Long productId);
}