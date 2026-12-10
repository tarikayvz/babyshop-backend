package babyshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import babyshop.entity.UserAddress;

@Repository
public interface UserAddressRepository
        extends JpaRepository<UserAddress, Long> {

    // ==========================================
    // GET USER ADDRESSES
    // ==========================================

    List<UserAddress>
        findByUserIdOrderByCreatedAtDescIdDesc(

            Long userId
        );

    // ==========================================
    // FIND ADDRESS WITH OWNERSHIP CHECK
    // ==========================================

    Optional<UserAddress> findByIdAndUserId(

        Long id,

        Long userId
    );

    // ==========================================
    // DEFAULT SHIPPING ADDRESS
    // ==========================================

    Optional<UserAddress>
        findByUserIdAndDefaultShippingTrue(

            Long userId
        );

    // ==========================================
    // DEFAULT BILLING ADDRESS
    // ==========================================

    Optional<UserAddress>
        findByUserIdAndDefaultBillingTrue(

            Long userId
        );

    // ==========================================
    // COUNT ADDRESSES
    // ==========================================

    long countByUserId(Long userId);

    // ==========================================
    // CHECK ADDRESS EXISTENCE
    // ==========================================

    boolean existsByIdAndUserId(

        Long id,

        Long userId
    );

    // ==========================================
    // FIND REPLACEMENT DEFAULT ADDRESS
    // ==========================================

    Optional<UserAddress>
        findFirstByUserIdAndIdNotOrderByCreatedAtDescIdDesc(

            Long userId,

            Long id
        );
}