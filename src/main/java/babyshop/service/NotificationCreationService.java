package babyshop.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import babyshop.enums.NotificationType;

import babyshop.repository.NotificationRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class NotificationCreationService {

    private final NotificationRepository notificationRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean create(

            Long userId,

            NotificationType type,

            String title,

            String message,

            Long referenceId,

            String eventKey) {

        if (userId == null
                || type == null
                || title == null
                || title.isBlank()
                || title.length() > 150
                || message == null
                || message.isBlank()
                || message.length() > 1000
                || eventKey == null
                || eventKey.isBlank()
                || eventKey.length() > 150) {

            throw new IllegalArgumentException(
                "Invalid notification data"
            );
        }
        
        int registered = notificationRepository.registerEvent(
        	    userId,
        	    eventKey
        	);

        	if (registered == 0) {

        	    return false;
        	}

        int inserted = notificationRepository.insertIfAbsent(

            userId,

            type.name(),

            title,

            message,

            referenceId,

            eventKey
        );

        return inserted > 0;
    }
}