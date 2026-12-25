package dev.fintrack.expenses;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

record ExpensePeriod(LocalDate startDate, LocalDate endDate) {
    static YearMonth parseMonth(String year, String month) {
        if (year == null || !year.matches("[0-9]{4}") || "0000".equals(year)
                || month == null || !month.matches("[1-9]|1[0-2]")) {
            throw new InvalidExpenseRequestException();
        }
        return YearMonth.of(Integer.parseInt(year), Integer.parseInt(month));
    }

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
