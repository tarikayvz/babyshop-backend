package babyshop.dto.notification;

import java.time.Instant;

import babyshop.enums.NotificationType;

public record NotificationResponse(

    Long id,

    NotificationType type,

    String title,

    String message,

    Long referenceId,

    boolean read,

    Instant readAt,

    Instant createdAt

) {}