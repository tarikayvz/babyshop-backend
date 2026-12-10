package babyshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;

import babyshop.entity.ReturnHistory;
import babyshop.enums.ReturnHistorySource;
import babyshop.enums.ReturnStatus;

public interface ReturnHistoryRepository
        extends JpaRepository<ReturnHistory, Long> {

    List<ReturnHistory>
        findByReturnRequestIdOrderByCreatedAtAscIdAsc(
            Long returnRequestId
    );

    List<ReturnHistory>
        findByReturnRequestIdOrderByCreatedAtDescIdDesc(
            Long returnRequestId
    );

    Optional<ReturnHistory>
        findFirstByReturnRequestIdOrderByCreatedAtDescIdDesc(
            Long returnRequestId
    );

    Page<ReturnHistory> findByReturnRequestId(
            Long returnRequestId,
            Pageable pageable
    );

    List<ReturnHistory>
        findByReturnRequestIdAndNewStatusOrderByCreatedAtAscIdAsc(
            Long returnRequestId,
            ReturnStatus newStatus
    );

    List<ReturnHistory>
        findByReturnRequestIdAndSourceOrderByCreatedAtAscIdAsc(
            Long returnRequestId,
            ReturnHistorySource source
    );

    long countByReturnRequestId(
            Long returnRequestId
    );
}