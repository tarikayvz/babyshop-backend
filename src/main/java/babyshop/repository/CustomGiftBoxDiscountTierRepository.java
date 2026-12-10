package babyshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import babyshop.entity.CustomGiftBoxDiscountTier;

public interface CustomGiftBoxDiscountTierRepository

        extends JpaRepository<CustomGiftBoxDiscountTier, Long> {

    List<CustomGiftBoxDiscountTier>
        findBySettingsIdOrderByMinQuantityAsc(
            Long settingsId
        );

    List<CustomGiftBoxDiscountTier>
        findBySettingsIdAndActiveTrueOrderByMinQuantityAsc(
            Long settingsId
        );

    Optional<CustomGiftBoxDiscountTier>
        findByIdAndSettingsId(

            Long id,

            Long settingsId
        );

    boolean existsBySettingsIdAndMinQuantity(

            Long settingsId,

            int minQuantity
    );

    boolean existsBySettingsIdAndMinQuantityAndIdNot(

            Long settingsId,

            int minQuantity,

            Long id
    );

    Optional<CustomGiftBoxDiscountTier>
        findFirstBySettingsIdAndActiveTrueAndMinQuantityLessThanEqualOrderByMinQuantityDesc(

            Long settingsId,

            int quantity
        );

    Optional<CustomGiftBoxDiscountTier>
        findFirstBySettingsIdAndActiveTrueAndMinQuantityGreaterThanOrderByMinQuantityAsc(

            Long settingsId,

            int quantity
        );

    long countBySettingsId(Long settingsId);
}