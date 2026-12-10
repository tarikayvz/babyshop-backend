package babyshop.entity;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import babyshop.enums.*;
@Getter @Setter @NoArgsConstructor @Entity
@Table(name="support_messages")
public class SupportMessage {
@Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
@Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
@Column(name="ticket_id",nullable=false) private Long ticketId;
@Column(name="sender_id",nullable=false) private Long senderId;
@Enumerated(EnumType.STRING) @Column(name="sender_type",nullable=false,length=20) private SupportMessageSender senderType;
@Column(nullable=false,length=5000) private String message;
@PrePersist void createTime(){createdAt=Instant.now();}
}
