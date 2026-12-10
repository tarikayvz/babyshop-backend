package babyshop.service;

import java.time.Instant;

import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.common.PageResponse;
import babyshop.dto.notification.*;

import babyshop.entity.Notification;
import babyshop.entity.User;

import babyshop.enums.UserRole;

import babyshop.exception.ApiException;

import babyshop.mapper.NotificationMapper;

import babyshop.repository.NotificationRepository;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class CustomerNotificationService {

    private final NotificationRepository notificationRepository;

    private final UserRepository userRepository;

    private final NotificationMapper notificationMapper;

    private void requireCustomer(Long userId) {

        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "USER_NOT_FOUND",
                "Kullanici bulunamadi"
            ));

        if (!user.isActive()
                || user.getRole() != UserRole.CUSTOMER) {

            throw new ApiException(
                HttpStatus.FORBIDDEN,
                "CUSTOMER_ACCESS_DENIED",
                "Musteri hesabi aktif degil"
            );
        }
    }

    private Notification requireNotification(
            Long userId,
            Long notificationId) {

        return notificationRepository
            .findByIdAndUserId(notificationId, userId)
            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "NOTIFICATION_NOT_FOUND",
                "Bildirim bulunamadi"
            ));
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> getNotifications(

            Long userId,

            Boolean read,

            int page,

            int size) {

        requireCustomer(userId);

        if (page < 0 || size < 1 || size > 100) {

            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_PAGINATION",
                "Sayfalama bilgileri gecersiz"
            );
        }

        Pageable pageable = PageRequest.of(

            page,

            size,

            Sort.by(
                Sort.Direction.DESC,
                "createdAt",
                "id"
            )
        );

        Page<Notification> notifications;

        if (read == null) {

            notifications = notificationRepository
                .findByUserId(userId, pageable);

        } else {

            notifications = notificationRepository
                .findByUserIdAndRead(
                    userId,
                    read,
                    pageable
                );
        }

        return PageResponse.from(
            notifications.map(notificationMapper::toResponse)
        );
    }

    @Transactional(readOnly = true)
    public NotificationResponse getNotification(
            Long userId,
            Long notificationId) {

        requireCustomer(userId);

        return notificationMapper.toResponse(
            requireNotification(userId, notificationId)
        );
    }

    @Transactional(readOnly = true)
    public NotificationCountResponse getCount(Long userId) {

        requireCustomer(userId);

        return new NotificationCountResponse(

            notificationRepository.countByUserId(userId),

            notificationRepository
                .countByUserIdAndReadFalse(userId)
        );
    }

    @Transactional
    public NotificationResponse markAsRead(
            Long userId,
            Long notificationId) {

        requireCustomer(userId);

        Notification notification = requireNotification(
            userId,
            notificationId
        );

        notification.markAsRead();

        notificationRepository.saveAndFlush(notification);

        return notificationMapper.toResponse(notification);
    }

    @Transactional
    public NotificationActionResponse markAllAsRead(Long userId) {

        requireCustomer(userId);

        int count = notificationRepository.markAllAsRead(
            userId,
            Instant.now().truncatedTo(ChronoUnit.MICROS)
        );

        return new NotificationActionResponse(
            count,
            "Bildirimler okundu olarak isaretlendi"
        );
    }

    @Transactional
    public void deleteNotification(
            Long userId,
            Long notificationId) {

        requireCustomer(userId);

        Notification notification = requireNotification(
            userId,
            notificationId
        );

        notificationRepository.delete(notification);
    }

    @Transactional
    public NotificationActionResponse deleteReadNotifications(
            Long userId) {

        requireCustomer(userId);

        int count = notificationRepository
            .deleteReadNotifications(userId);

        return new NotificationActionResponse(
            count,
            "Okunan bildirimler silindi"
        );
    }
}