package babyshop.scheduler;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import babyshop.dto.mail.MailProcessingData;
import babyshop.service.MailService;
import babyshop.service.MailOutboxTransactionService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
    name = "app.mail.outbox.enabled",
    havingValue = "true",
    matchIfMissing = true
)
public class MailOutboxScheduler {

    private static final Logger logger =
        LoggerFactory.getLogger(
            MailOutboxScheduler.class
        );

    private final MailService mailService;

    private final MailOutboxTransactionService
            transactionService;

    @Value("${app.mail.outbox.batch-size:20}")
    private int batchSize;

    @Value("${app.mail.enabled:true}")
    private boolean mailEnabled;

    // ==========================================
    // PROCESS QUEUE
    // ==========================================

    @Scheduled(
        fixedDelayString =
            "${app.mail.outbox.fixed-delay-ms:10000}",

        initialDelayString =
            "${app.mail.outbox.initial-delay-ms:15000}"
    )
    public void processQueue() {

        if (!mailEnabled) {

            return;
        }

        for (int i = 0; i < batchSize; i++) {

            Optional<MailProcessingData> optional =
                transactionService.claimNext();

            if (optional.isEmpty()) {

                break;
            }

            MailProcessingData mail =
                    optional.get();

            try {

                mailService.send(

                    mail.recipient(),

                    mail.subject(),

                    mail.content()
                );

            } catch (Exception exception) {

                transactionService.markFailed(

                    mail.id(),

                    mail.processingToken(),

                    exception.getClass().getSimpleName()
                );

                logger.warn(
                    "Mail gonderilemedi. mailId={}",
                    mail.id()
                );

                continue;
            }

            transactionService.markSent(

                mail.id(),

                mail.processingToken()
            );

            logger.info(
                "Mail gonderildi. mailId={}",
                mail.id()
            );
        }
    }

    // ==========================================
    // RECOVER STUCK MAILS
    // ==========================================

    @Scheduled(
        fixedDelayString =
            "${app.mail.outbox.recovery-delay-ms:60000}"
    )
    public void recoverStuckMails() {

        int recovered =
            transactionService.recoverStuckMails();

        if (recovered > 0) {

            logger.warn(
                "{} mail yeniden kuyruga alindi veya basarisiz olarak kapatildi",
                recovered
            );
        }
    }
}