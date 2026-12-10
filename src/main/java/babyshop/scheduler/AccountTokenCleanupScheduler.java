package babyshop.scheduler;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class AccountTokenCleanupScheduler {
    private final JdbcTemplate jdbcTemplate;

    @Scheduled(fixedDelayString = "${app.mail.token-cleanup-delay-ms:3600000}", initialDelayString = "${app.mail.token-cleanup-initial-delay-ms:60000}")
    @Transactional
    public void cleanup() {
        Instant cutoff = Instant.now().minus(7, ChronoUnit.DAYS);
        jdbcTemplate.update("""
            DELETE FROM account_tokens WHERE id IN (
                SELECT id FROM account_tokens
                WHERE expires_at < ?
                ORDER BY expires_at, id
                LIMIT 1000 FOR UPDATE SKIP LOCKED
            )
            """, java.sql.Timestamp.from(cutoff));
    }
}
