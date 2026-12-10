package babyshop.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import babyshop.dto.account.*;
import babyshop.service.EmailVerificationService;
import babyshop.service.PasswordService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AccountController {

    private final EmailVerificationService
            emailVerificationService;

    private final PasswordService passwordService;

    @PostMapping("/resend-verification")
    public AccountActionResponse resendVerification(
            @Valid @RequestBody EmailRequest request) {

        return emailVerificationService
            .sendVerification(request.email());
    }

    @PostMapping("/verify-email")
    public AccountActionResponse verifyEmail(
            @Valid @RequestBody VerifyEmailRequest request) {

        return emailVerificationService
            .verifyEmail(request.token());
    }

    @PostMapping("/forgot-password")
    public AccountActionResponse forgotPassword(
            @Valid @RequestBody EmailRequest request) {

        return passwordService
            .forgotPassword(request.email());
    }

    @PostMapping("/reset-password")
    public AccountActionResponse resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        return passwordService.resetPassword(request);
    }

    @PostMapping("/change-password")
    public AccountActionResponse changePassword(

            @AuthenticationPrincipal Jwt jwt,

            @Valid @RequestBody
            ChangePasswordRequest request) {

        return passwordService.changePassword(
            Long.valueOf(jwt.getSubject()),
            request
        );
    }
}