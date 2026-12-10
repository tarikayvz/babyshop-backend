package babyshop.dto.support;
import jakarta.validation.constraints.*;
import babyshop.enums.*;
public final class SupportRequests {
 public record Create(@NotBlank @Size(max=150) String subject,@NotNull SupportTicketCategory category,@Positive Long orderId,@NotBlank @Size(max=5000) String message) {}
 public record Message(@NotBlank @Size(max=5000) String message) {}
 public record Status(@NotNull SupportTicketStatus status,@Size(max=500) String reason) {}
 public record Priority(@NotNull SupportTicketPriority priority) {}
 public record Assign(@NotNull @Positive Long adminId) {}
}