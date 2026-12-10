package babyshop.repository;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import babyshop.entity.Notification;

public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    Page<Notification> findByUserId(
        Long userId,
        Pageable pageable
    );

    Page<Notification> findByUserIdAndRead(
        Long userId,
        boolean read,
        Pageable pageable
    );

    Optional<Notification> findByIdAndUserId(
        Long id,
        Long userId
    );

    long countByUserId(Long userId);

    long countByUserIdAndReadFalse(Long userId);

    void deleteByIdAndUserId(Long id, Long userId);

    @Modifying
    @Query("""
        UPDATE Notification n
        SET n.read = true,
            n.readAt = :now
        WHERE n.user.id = :userId
        AND n.read = false
        """)
    int markAllAsRead(
        @Param("userId") Long userId,
        @Param("now") Instant now
    );

    @Modifying
    @Query("""
        DELETE FROM Notification n
        WHERE n.user.id = :userId
        AND n.read = true
        """)
    int deleteReadNotifications(
        @Param("userId") Long userId
    );

    @Modifying
    @Query(value = """
        INSERT INTO notifications (
            user_id,
            type,
            title,
            message,
            reference_id,
            event_key,
            is_read,
            created_at
        )
        VALUES (
            :userId,
            :type,
            :title,
            :message,
            :referenceId,
            :eventKey,
            FALSE,
            NOW()
        )
        ON CONFLICT (user_id, event_key)
        DO NOTHING
        """, nativeQuery = true)
    int insertIfAbsent(

        @Param("userId") Long userId,

        @Param("type") String type,

        @Param("title") String title,

        @Param("message") String message,

        @Param("referenceId") Long referenceId,

        @Param("eventKey") String eventKey
    );
    
    @Modifying
    @Query(value = """
        INSERT INTO notification_events (
            user_id,
            event_key
        )
        VALUES (
            :userId,
            :eventKey
        )
        ON CONFLICT DO NOTHING
        """, nativeQuery = true)
    int registerEvent(

        @Param("userId") Long userId,

        @Param("eventKey") String eventKey
    );
}