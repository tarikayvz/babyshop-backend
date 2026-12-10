package babyshop.repository;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import babyshop.entity.MailOutbox;
import babyshop.enums.MailOutboxStatus;

public interface MailOutboxRepository
        extends JpaRepository<MailOutbox, Long> {

    Optional<MailOutbox> findByEventKey(
        String eventKey
    );

    Page<MailOutbox> findByStatus(
        MailOutboxStatus status,
        Pageable pageable
    );

    long countByStatus(
        MailOutboxStatus status
    );

    // ==========================================
    // IDEMPOTENT INSERT
    // ==========================================

    @Modifying
    @Query(value = """
        INSERT INTO mail_outbox (
            recipient,
            subject,
            content,
            event_key,
            status,
            attempt_count,
            max_attempts,
            next_attempt_at,
            created_at,
            updated_at
        )
        VALUES (
            :recipient,
            :subject,
            :content,
            :eventKey,
            'PENDING',
            0,
            :maxAttempts,
            NOW(),
            NOW(),
            NOW()
        )
        ON CONFLICT (event_key) DO NOTHING
        """, nativeQuery = true)
    int insertIfAbsent(

        @Param("recipient") String recipient,

        @Param("subject") String subject,

        @Param("content") String content,

        @Param("eventKey") String eventKey,

        @Param("maxAttempts") int maxAttempts
    );

    // ==========================================
    // CLAIM NEXT MAIL
    // ==========================================

    @Query(value = """
        SELECT *
        FROM mail_outbox
        WHERE status IN ('PENDING', 'RETRY')
          AND next_attempt_at <= NOW()
          AND attempt_count < max_attempts
        ORDER BY next_attempt_at ASC, id ASC
        LIMIT 1
        FOR UPDATE SKIP LOCKED
        """, nativeQuery = true)
    Optional<MailOutbox> findNextForProcessing();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT m
        FROM MailOutbox m
        WHERE m.id = :id
        """)
    Optional<MailOutbox> findByIdForUpdate(

        @Param("id") Long id
    );

    // ==========================================
    // RECOVER STUCK MAILS
    // ==========================================

    @Modifying
    @Query(value = """
        UPDATE mail_outbox
        SET status = CASE
                WHEN attempt_count >= max_attempts
                THEN 'FAILED'
                ELSE 'RETRY'
            END,
            processing_started_at = NULL,
            processing_token = NULL,
            next_attempt_at = NOW(),
            last_error = 'PROCESSING_TIMEOUT',
            updated_at = NOW()
        WHERE status = 'PROCESSING'
          AND processing_started_at < :cutoff
        """, nativeQuery = true)
    int recoverStuckMails(

        @Param("cutoff") Instant cutoff
    );
}