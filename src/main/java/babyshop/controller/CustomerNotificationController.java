package babyshop.controller;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.common.PageResponse;
import babyshop.dto.notification.*;

import babyshop.service.CustomerNotificationService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/notifications")
@RequiredArgsConstructor
public class CustomerNotificationController {

    private final CustomerNotificationService notificationService;

    @GetMapping
    public PageResponse<NotificationResponse> getNotifications(

            @AuthenticationPrincipal Jwt jwt,

            @RequestParam(required = false) Boolean read,

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "20") int size) {

        return notificationService.getNotifications(
            getUserId(jwt),
            read,
            page,
            size
        );
    }

    @GetMapping("/count")
    public NotificationCountResponse getCount(

            @AuthenticationPrincipal Jwt jwt) {

        return notificationService.getCount(
            getUserId(jwt)
        );
    }

    @GetMapping("/{notificationId}")
    public NotificationResponse getNotification(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long notificationId) {

        return notificationService.getNotification(
            getUserId(jwt),
            notificationId
        );
    }

    @PatchMapping("/{notificationId}/read")
    public NotificationResponse markAsRead(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long notificationId) {

        return notificationService.markAsRead(
            getUserId(jwt),
            notificationId
        );
    }

    @PatchMapping("/read-all")
    public NotificationActionResponse markAllAsRead(

            @AuthenticationPrincipal Jwt jwt) {

        return notificationService.markAllAsRead(
            getUserId(jwt)
        );
    }

    @DeleteMapping("/{notificationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteNotification(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long notificationId) {

        notificationService.deleteNotification(
            getUserId(jwt),
            notificationId
        );
    }

    @DeleteMapping("/read")
    public NotificationActionResponse deleteReadNotifications(

            @AuthenticationPrincipal Jwt jwt) {

        return notificationService.deleteReadNotifications(
            getUserId(jwt)
        );
    }

    private Long getUserId(Jwt jwt) {

        return Long.valueOf(jwt.getSubject());
    }
}