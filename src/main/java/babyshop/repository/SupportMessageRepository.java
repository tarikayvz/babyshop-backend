package babyshop.repository;
import babyshop.entity.SupportMessage;
import babyshop.enums.*;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface SupportMessageRepository extends JpaRepository<SupportMessage,Long> {
Page<SupportMessage> findByTicketIdOrderByIdAsc(Long ticketId,Pageable pageable);
}
