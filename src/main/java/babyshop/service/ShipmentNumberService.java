package babyshop.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Service;

@Service
public class ShipmentNumberService {

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.BASIC_ISO_DATE;

    public String generateShipmentNumber() {

        String date = LocalDate.now(ZONE_ID)
                .format(DATE_FORMAT);

        String uniquePart = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .toUpperCase(Locale.ROOT);

        return "SHP-" + date + "-" + uniquePart;
    }
}