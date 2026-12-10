package babyshop.dto.auth;

import java.time.Instant;

import babyshop.enums.UserRole;

public record UserResponse(

    Long id,
    String firstName,
    String lastName,
    String email,
    String phone,
    UserRole role,
    boolean emailVerified,
    Instant createdAt

) {}