package dev.fintrack.periods;

import dev.fintrack.validation.InvalidRequestException;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

/** Inclusive query dates; unlike entry dates, query periods may be in the future. */
public record DatePeriod(LocalDate startDate, LocalDate endDate) {
    public static YearMonth parseMonth(String year, String month) {
        if (year == null || !year.matches("[0-9]{4}") || "0000".equals(year)
                || month == null || !month.matches("[1-9]|1[0-2]")) {
            throw new InvalidRequestException();
        }
        return YearMonth.of(Integer.parseInt(year), Integer.parseInt(month));
    }

    public static DatePeriod parse(String startDate, String endDate) {
        if (startDate == null && endDate == null) return null;
        LocalDate start = parseDate(startDate);
        LocalDate end = parseDate(endDate);
        if (start.isAfter(end)) throw new InvalidRequestException();
        return new DatePeriod(start, end);
    }

    private static LocalDate parseDate(String value) {
        if (value == null || !value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
            throw new InvalidRequestException();
        }
        try {
            LocalDate date = LocalDate.parse(value);
            if (date.getYear() < 1) throw new InvalidRequestException();
            return date;
        } catch (DateTimeParseException exception) {
            throw new InvalidRequestException();
        }
    }
}
