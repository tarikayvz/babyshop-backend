package babyshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import babyshop.entity.OrderAddress;
import babyshop.enums.OrderAddressType;

@Repository
public interface OrderAddressRepository
        extends JpaRepository<OrderAddress, Long> {

    List<OrderAddress> findByOrderIdOrderByIdAsc(

            Long orderId
    );

    Optional<OrderAddress> findByOrderIdAndAddressType(

            Long orderId,

            OrderAddressType addressType
    );

    boolean existsByOrderIdAndAddressType(

            Long orderId,

            OrderAddressType addressType
    );
}