package babyshop.dto.mail;
import java.time.Instant;
import babyshop.enums.MailOutboxStatus;
public record AdminMailResponse(Long id, String recipient, String subject, String eventKey, MailOutboxStatus status, int attemptCount, int maxAttempts, Instant nextAttemptAt, Instant sentAt, String lastError, Instant createdAt) {}
