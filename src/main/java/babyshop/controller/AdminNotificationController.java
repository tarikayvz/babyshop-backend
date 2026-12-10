package babyshop.controller;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.notification.*;

import babyshop.service.AdminNotificationService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/notifications")
@RequiredArgsConstructor
public class AdminNotificationController {

    private final AdminNotificationService notificationService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NotificationActionResponse sendNotification(

            @AuthenticationPrincipal Jwt jwt,

            @Valid @RequestBody
            AdminNotificationRequest request) {

        return notificationService.sendNotification(

            Long.valueOf(jwt.getSubject()),

            request
        );
    }
}