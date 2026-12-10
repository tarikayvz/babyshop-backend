package babyshop.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import babyshop.entity.User;
import babyshop.event.AccountMailEvent;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AccountMailService {

    private final ApplicationEventPublisher eventPublisher;

    @Value("${app.mail.frontend-base-url}")
    private String frontendBaseUrl;

    @Value("${app.mail.verification-expiration-hours:24}")
    private long verificationHours;

    @Value("${app.mail.reset-expiration-minutes:15}")
    private long resetMinutes;

    public void sendVerification(
            User user,
            String token) {

        String link = baseUrl()
                + "/verify-email#token="
                + token;

        String content = """
            Merhaba %s,

            Babyshop hesabiniz olusturuldu.

            E-posta adresinizi dogrulamak icin
            asagidaki baglantiyi kullanabilirsiniz:

            %s

            Baglanti %d saat boyunca gecerlidir.

            Babyshop
            """.formatted(
                user.getFirstName(),
                link,
                verificationHours
            );

        eventPublisher.publishEvent(
            new AccountMailEvent(
                user.getEmail(),
                "Babyshop - E-posta dogrulama",
                content
            )
        );
    }

    public void sendPasswordReset(
            User user,
            String token) {

        String link = baseUrl()
                + "/reset-password#token="
                + token;

        String content = """
            Merhaba %s,

            Hesabiniz icin sifre sifirlama talebi alindi.

            Yeni sifre belirlemek icin:

            %s

            Baglanti %d dakika boyunca gecerlidir.

            Bu talebi siz olusturmadiysaniz
            e-postayi dikkate almayiniz.

            Babyshop
            """.formatted(
                user.getFirstName(),
                link,
                resetMinutes
            );

        eventPublisher.publishEvent(
            new AccountMailEvent(
                user.getEmail(),
                "Babyshop - Sifre sifirlama",
                content
            )
        );
    }

    public void sendPasswordChanged(User user) {

        eventPublisher.publishEvent(
            new AccountMailEvent(
                user.getEmail(),
                "Babyshop - Sifreniz degistirildi",
                """
                Hesabinizin sifresi degistirildi.

                Bu islemi siz yapmadiysaniz
                destek ekibimizle iletisime geciniz.

                Babyshop
                """
            )
        );
    }

    private String baseUrl() {

        return frontendBaseUrl.replaceAll("/+$", "");
    }
}