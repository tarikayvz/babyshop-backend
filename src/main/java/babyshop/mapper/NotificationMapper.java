package babyshop.mapper;

import org.springframework.stereotype.Component;

import babyshop.entity.Notification;
import babyshop.dto.notification.NotificationResponse;

@Component
public class NotificationMapper {

    public NotificationResponse toResponse(
            Notification notification) {

        return new NotificationResponse(

            notification.getId(),

            notification.getType(),

            notification.getTitle(),

            notification.getMessage(),

            notification.getReferenceId(),

            notification.isRead(),

            notification.getReadAt(),

            notification.getCreatedAt()
        );
    }
}