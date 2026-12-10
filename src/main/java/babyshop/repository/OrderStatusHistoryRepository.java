package babyshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import babyshop.entity.OrderStatusHistory;

@Repository
public interface OrderStatusHistoryRepository
        extends JpaRepository<OrderStatusHistory, Long> {

    List<OrderStatusHistory>
        findByOrderIdOrderByCreatedAtAscIdAsc(

            Long orderId
        );

    Optional<OrderStatusHistory>
        findFirstByOrderIdOrderByCreatedAtDescIdDesc(

            Long orderId
        );

    long countByOrderId(Long orderId);
}