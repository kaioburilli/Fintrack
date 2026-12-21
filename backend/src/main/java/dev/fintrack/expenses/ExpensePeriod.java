package dev.fintrack.expenses;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

record ExpensePeriod(LocalDate startDate, LocalDate endDate) {
    static ExpensePeriod parse(String startDate, String endDate) {
        if (startDate == null && endDate == null) return null;
        LocalDate start = parseDate(startDate);
        LocalDate end = parseDate(endDate);
        if (start.isAfter(end)) throw new InvalidExpenseRequestException();
        return new ExpensePeriod(start, end);
    }

    private static LocalDate parseDate(String value) {
        if (value == null || !value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
            throw new InvalidExpenseRequestException();
        }
        try {
            LocalDate date = LocalDate.parse(value);
            if (date.getYear() < 1) throw new InvalidExpenseRequestException();
            return date;
        } catch (DateTimeParseException exception) {
            throw new InvalidExpenseRequestException();
        }
    }
}
