package babyshop.dto.notification;

import jakarta.validation.constraints.*;

public record AdminNotificationRequest(

    @NotNull
    @Positive
    Long userId,

    @NotBlank
    @Size(max = 150)
    String title,

    @NotBlank
    @Size(max = 1000)
    String message

) {}