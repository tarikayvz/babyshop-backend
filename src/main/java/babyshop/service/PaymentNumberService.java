package babyshop.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Service;

@Service
public class PaymentNumberService {

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.BASIC_ISO_DATE;

    public String generatePaymentNumber() {

        String date = LocalDate.now(ZONE_ID)
                .format(DATE_FORMATTER);

        String uniquePart = UUID.randomUUID()

                .toString()

                .replace("-", "")

                .toUpperCase(Locale.ROOT);

        return "PAY-" + date + "-" + uniquePart;
    }

    public String generateRefundNumber() {

        String date = LocalDate.now(ZONE_ID)
                .format(DATE_FORMATTER);

        String uniquePart = UUID.randomUUID()

                .toString()

                .replace("-", "")

                .toUpperCase(Locale.ROOT);

        return "REF-" + date + "-" + uniquePart;
    }
}