package babyshop.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionPhase;

import babyshop.service.MailService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class AccountMailEventListener {

    private static final Logger logger =
        LoggerFactory.getLogger(
            AccountMailEventListener.class
        );

    private final MailService mailService;

    @TransactionalEventListener(
        phase = TransactionPhase.AFTER_COMMIT
    )
    public void handle(AccountMailEvent event) {

        try {

            mailService.send(
                event.email(),
                event.subject(),
                event.content()
            );

        } catch (Exception exception) {

            logger.error(
                "Hesap e-postasi gonderilemedi: {}",
                exception.getClass().getSimpleName()
            );
        }
    }
}