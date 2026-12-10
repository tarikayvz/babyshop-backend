package babyshop.repository;
import babyshop.entity.SupportTicket;
import babyshop.enums.*;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface SupportTicketRepository extends JpaRepository<SupportTicket,Long> {
Optional<SupportTicket> findByIdAndUserId(Long id,Long userId);
Page<SupportTicket> findByUserId(Long userId,Pageable pageable);
Page<SupportTicket> findByStatus(SupportTicketStatus status,Pageable pageable);
Page<SupportTicket> findByUserIdAndStatus(Long userId,SupportTicketStatus status,Pageable pageable);
long countByStatus(SupportTicketStatus status);
@Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select t from SupportTicket t where t.id=:id") Optional<SupportTicket> findByIdForUpdate(@Param("id") Long id);
}
