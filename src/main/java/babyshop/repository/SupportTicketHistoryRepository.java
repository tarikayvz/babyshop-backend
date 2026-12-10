package babyshop.repository;
import babyshop.entity.SupportTicketHistory;
import babyshop.enums.*;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface SupportTicketHistoryRepository extends JpaRepository<SupportTicketHistory,Long> {
Page<SupportTicketHistory> findByTicketIdOrderByIdAsc(Long ticketId,Pageable pageable);
}
