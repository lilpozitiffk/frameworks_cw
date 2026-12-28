package ua.sumdu.traveler.web;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Component("fmt")
public class ViewFormats {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final Clock clock;

    public ViewFormats(Clock clock) {
        this.clock = clock;
    }

    public String dateTime(OffsetDateTime value) {
        return value == null ? "—" : value.atZoneSameInstant(clock.getZone()).format(DATE_TIME);
    }

    public String money(BigDecimal value, String currency) {
        if (value == null) {
            return "—";
        }
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ROOT);
        symbols.setGroupingSeparator(' ');
        symbols.setDecimalSeparator(',');
        DecimalFormat format = new DecimalFormat("#,##0.00", symbols);
        return format.format(value.setScale(2, RoundingMode.HALF_UP)) + (currency == null ? "" : " " + currency);
    }
}
