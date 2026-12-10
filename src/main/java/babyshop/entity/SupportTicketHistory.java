package babyshop.entity;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import babyshop.enums.*;
@Getter @Setter @NoArgsConstructor @Entity
@Table(name="support_ticket_histories")
public class SupportTicketHistory {
@Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
@Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
@Column(name="ticket_id",nullable=false) private Long ticketId;
@Column(name="changed_by",nullable=false) private Long changedBy;
@Enumerated(EnumType.STRING) @Column(name="previous_status",length=30) private SupportTicketStatus previousStatus;
@Enumerated(EnumType.STRING) @Column(name="new_status",nullable=false,length=30) private SupportTicketStatus newStatus;
@Column(length=500) private String reason;
@PrePersist void createTime(){createdAt=Instant.now();}
}
