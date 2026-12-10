package babyshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import babyshop.entity.ProductOptionValue;

public interface ProductOptionValueRepository
        extends JpaRepository<ProductOptionValue, Long> {

    List<ProductOptionValue>
        findByOptionIdOrderBySortOrderAscIdAsc(
            Long optionId
        );

    Optional<ProductOptionValue> findByIdAndOptionId(
            Long id,
            Long optionId
    );

    boolean existsByOptionIdAndValueIgnoreCase(
            Long optionId,
            String value
    );

    boolean existsByOptionIdAndValueIgnoreCaseAndIdNot(
            Long optionId,
            String value,
            Long id
    );

    long countByOptionId(Long optionId);
}