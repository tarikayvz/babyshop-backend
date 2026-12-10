package babyshop.dto.notification;

public record NotificationCountResponse(

    long totalCount,

    long unreadCount

) {}