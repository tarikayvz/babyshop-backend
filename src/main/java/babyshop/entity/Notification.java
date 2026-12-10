package babyshop.entity;

import java.time.Instant;

import jakarta.persistence.*;

import babyshop.enums.NotificationType;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "notifications")
@Getter
@Setter
@NoArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private NotificationType type;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 1000)
    private String message;

    @Column(name = "reference_id")
    private Long referenceId;

    @Column(name = "event_key", nullable = false, length = 150)
    private String eventKey;

    @Column(name = "is_read", nullable = false)
    private boolean read;

    @Column(name = "read_at")
    private Instant readAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    public void prePersist() {

        if (createdAt == null) {

            createdAt = Instant.now()
                .truncatedTo(ChronoUnit.MICROS);
        }
    }

    public void markAsRead() {

        if (!read) {

            read = true;

            readAt = Instant.now()
                .truncatedTo(ChronoUnit.MICROS);
        }
    }
}