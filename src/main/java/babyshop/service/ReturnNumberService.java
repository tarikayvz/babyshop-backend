package babyshop.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Service;

@Service
public class ReturnNumberService {

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    public String generateReturnNumber() {

        String date = LocalDate.now(ZONE_ID)
                .format(DateTimeFormatter.BASIC_ISO_DATE);

        String uniquePart = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .toUpperCase(Locale.ROOT);

        return "RET-" + date + "-" + uniquePart;
    }
}