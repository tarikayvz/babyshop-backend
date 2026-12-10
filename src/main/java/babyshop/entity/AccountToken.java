package babyshop.entity;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import jakarta.persistence.*;

import babyshop.enums.AccountTokenType;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "account_tokens")
@Getter
@Setter
@NoArgsConstructor
public class AccountToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "token_type", nullable = false, length = 30)
    private AccountTokenType tokenType;

    @Column(
        name = "token_hash",
        nullable = false,
        unique = true,
        length = 64
    )
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(
        name = "created_at",
        nullable = false,
        updatable = false
    )
    private Instant createdAt;

    @PrePersist
    public void prePersist() {

        if (createdAt == null) {

            createdAt = Instant.now()
                .truncatedTo(ChronoUnit.MICROS);
        }
    }

    public boolean isExpired() {

        return !expiresAt.isAfter(Instant.now());
    }

    public boolean isUsed() {

        return usedAt != null;
    }

    public boolean isRevoked() {

        return revokedAt != null;
    }

    public boolean isValid() {

        return !isExpired()
            && !isUsed()
            && !isRevoked();
    }
}