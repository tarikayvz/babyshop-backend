package babyshop.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Service;

@Service
public class OrderNumberService {

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMdd");

    public String generateOrderNumber() {

        String date = LocalDate.now(ZONE_ID)
                .format(FORMATTER);

        String randomPart = UUID.randomUUID()

                .toString()

                .replace("-", "")

                .toUpperCase(Locale.ROOT);

        return "BS-" + date + "-" + randomPart;
    }
}