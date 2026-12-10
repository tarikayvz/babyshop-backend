package babyshop.entity;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import babyshop.enums.*;
@Getter @Setter @NoArgsConstructor @Entity
@Table(name="support_tickets")
public class SupportTicket {
@Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
@Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
@Column(name="user_id",nullable=false) private Long userId;
@Column(name="order_id") private Long orderId;
@Column(name="assigned_admin_id") private Long assignedAdminId;
@Column(nullable=false,length=150) private String subject;
@Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private SupportTicketCategory category;
@Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private SupportTicketPriority priority=SupportTicketPriority.NORMAL;
@Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private SupportTicketStatus status=SupportTicketStatus.OPEN;
@Column(name="updated_at",nullable=false) private Instant updatedAt;
@PreUpdate void updateTime(){updatedAt=Instant.now();}
@PrePersist void createTime(){createdAt=Instant.now();updatedAt=createdAt;}
}
