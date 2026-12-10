package babyshop.service;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.notification.AdminNotificationRequest;
import babyshop.dto.notification.NotificationActionResponse;

import babyshop.entity.User;

import babyshop.enums.NotificationType;
import babyshop.enums.UserRole;

import babyshop.exception.ApiException;

import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminNotificationService {

    private final UserRepository userRepository;

    private final NotificationCreationService creationService;

    @Transactional
    public NotificationActionResponse sendNotification(

            Long adminId,

            AdminNotificationRequest request) {

        User admin = userRepository.findById(adminId)
            .orElseThrow(() -> new ApiException(
                HttpStatus.FORBIDDEN,
                "ADMIN_ACCESS_DENIED",
                "Admin bulunamadi"
            ));

        if (!admin.isActive()
                || admin.getRole() != UserRole.ADMIN) {

            throw new ApiException(
                HttpStatus.FORBIDDEN,
                "ADMIN_ACCESS_DENIED",
                "Admin yetkisi gerekli"
            );
        }

        User customer = userRepository
            .findById(request.userId())
            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "CUSTOMER_NOT_FOUND",
                "Musteri bulunamadi"
            ));

        if (!customer.isActive()
                || customer.getRole() != UserRole.CUSTOMER) {

            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_CUSTOMER",
                "Musteri hesabi aktif degil"
            );
        }

        boolean created = creationService.create(

            customer.getId(),

            NotificationType.ANNOUNCEMENT,

            request.title().trim(),

            request.message().trim(),

            null,

            "ADMIN_ANNOUNCEMENT_" + UUID.randomUUID()
        );

        return new NotificationActionResponse(

            created ? 1 : 0,

            "Bildirim gonderildi"
        );
    }
}