package babyshop.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.repository.MailOutboxRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MailOutboxService {

    private final MailOutboxRepository repository;

    @Value("${app.mail.outbox.max-attempts:5}")
    private int maxAttempts;

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean enqueue(
            String recipient,
            String subject,
            String content,
            String eventKey) {

        if (recipient == null
                || recipient.isBlank()
                || recipient.length() > 255
                || recipient.contains("\r")
                || recipient.contains("\n")

                || subject == null
                || subject.isBlank()
                || subject.length() > 200
                || subject.contains("\r")
                || subject.contains("\n")

                || content == null
                || content.isBlank()
                || content.length() > 50000

                || eventKey == null
                || eventKey.isBlank()
                || eventKey.length() > 150

                || maxAttempts < 1) {

            throw new IllegalArgumentException(
                "Gecersiz mail outbox verisi"
            );
        }

        return repository.insertIfAbsent(

            recipient.trim(),

            subject,

            content,

            eventKey,

            maxAttempts

        ) > 0;
    }
}