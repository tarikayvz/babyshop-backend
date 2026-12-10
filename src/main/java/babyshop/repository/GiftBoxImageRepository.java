package babyshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import babyshop.entity.GiftBoxImage;

public interface GiftBoxImageRepository

        extends JpaRepository<GiftBoxImage, Long> {

    List<GiftBoxImage>
        findByGiftBoxIdOrderBySortOrderAscIdAsc(
            Long giftBoxId
        );

    Optional<GiftBoxImage> findByIdAndGiftBoxId(

            Long id,

            Long giftBoxId
    );

    Optional<GiftBoxImage>
        findByGiftBoxIdAndPrimaryImageTrue(
            Long giftBoxId
        );

    long countByGiftBoxId(Long giftBoxId);
}