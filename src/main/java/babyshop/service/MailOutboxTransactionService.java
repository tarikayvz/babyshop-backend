package babyshop.service;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.mail.MailProcessingData;
import babyshop.entity.MailOutbox;
import babyshop.enums.MailOutboxStatus;
import babyshop.repository.MailOutboxRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MailOutboxTransactionService {

    private final MailOutboxRepository repository;

    @Value("${app.mail.outbox.processing-timeout-minutes:10}")
    private long processingTimeoutMinutes;

    // ==========================================
    // CLAIM
    // ==========================================

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Optional<MailProcessingData> claimNext() {

        return repository.findNextForProcessing()
            .map(mail -> {

                mail.setStatus(
                    MailOutboxStatus.PROCESSING
                );

                mail.setAttemptCount(
                    mail.getAttemptCount() + 1
                );

                mail.setProcessingStartedAt(
                    Instant.now()
                );

                mail.setProcessingToken(
                    UUID.randomUUID().toString()
                );

                repository.saveAndFlush(mail);

                return new MailProcessingData(

                    mail.getId(),

                    mail.getRecipient(),

                    mail.getSubject(),

                    mail.getContent(),

                    mail.getProcessingToken()
                );
            });
    }

    // ==========================================
    // SUCCESS
    // ==========================================

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markSent(
            Long mailId,
            String processingToken) {

        MailOutbox mail = repository
            .findByIdForUpdate(mailId)
            .orElse(null);

        if (!ownsProcessing(mail, processingToken)) {

            return;
        }

        mail.setStatus(MailOutboxStatus.SENT);

        mail.setSentAt(Instant.now());

        mail.setProcessingStartedAt(null);

        mail.setProcessingToken(null);

        mail.setLastError(null);

        repository.save(mail);
    }

    // ==========================================
    // FAILURE
    // ==========================================

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(
            Long mailId,
            String processingToken,
            String errorCode) {

        MailOutbox mail = repository
            .findByIdForUpdate(mailId)
            .orElse(null);

        if (!ownsProcessing(mail, processingToken)) {

            return;
        }

        mail.setProcessingStartedAt(null);

        mail.setProcessingToken(null);

        mail.setLastError(errorCode);

        if (mail.getAttemptCount()
                >= mail.getMaxAttempts()) {

            mail.setStatus(
                MailOutboxStatus.FAILED
            );

        } else {

            mail.setStatus(
                MailOutboxStatus.RETRY
            );

            long delaySeconds =
                calculateRetryDelay(
                    mail.getAttemptCount()
                );

            mail.setNextAttemptAt(
                Instant.now()
                    .plusSeconds(delaySeconds)
            );
        }

        repository.save(mail);
    }

    // ==========================================
    // RECOVERY
    // ==========================================

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int recoverStuckMails() {

        Instant cutoff = Instant.now()
            .minusSeconds(
                processingTimeoutMinutes * 60
            );

        return repository.recoverStuckMails(
            cutoff
        );
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private boolean ownsProcessing(
            MailOutbox mail,
            String processingToken) {

        return mail != null

            && mail.getStatus()
                == MailOutboxStatus.PROCESSING

            && processingToken != null

            && Objects.equals(
                mail.getProcessingToken(),
                processingToken
            );
    }

    private long calculateRetryDelay(int attempt) {

        int exponent = Math.min(
            Math.max(attempt - 1, 0),
            6
        );

        return Math.min(
            60L * (1L << exponent),
            3600L
        );
    }
}