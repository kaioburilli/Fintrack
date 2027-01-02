package dev.fintrack.periods;

import dev.fintrack.validation.InvalidRequestException;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DatePeriodTests {
    // AC-FP-04/06/07 and AC-05/08 of 005: shared lexical/calendar rules.
    @ParameterizedTest
    @MethodSource("invalidPeriods")
    void rejectsInvalidPeriods(String start, String end) {
        assertThatThrownBy(() -> DatePeriod.parse(start, end)).isInstanceOf(InvalidRequestException.class);
    }

    static Stream<Arguments> invalidPeriods() {
        var invalidDates = Stream.of("", "2026-02-29", "2026-04-31", "0000-01-01", "10000-01-01",
                "01/11/2026", "2026-1-01", "2026-01-1", "text", " 2026-11-01", "2026-11-01 ",
                "2026-11-01\n", "2026-11-01T00:00:00Z", "2026-11-01+03:00", "２０２６-11-01");
        return Stream.concat(Stream.of(Arguments.of(null, "2026-11-30"), Arguments.of("2026-11-01", null),
                        Arguments.of("2026-12-01", "2026-11-01")),
                invalidDates.flatMap(value -> Stream.of(Arguments.of(value, "9999-12-31"),
                        Arguments.of("0001-01-01", value))));
    }

    @Test
    void acceptsNoFilterLeapDayExtremesSameDayAndFuture() {
        assertThat(DatePeriod.parse(null, null)).isNull();
        for (String value : new String[] {"0001-01-01", "2024-02-29", "2099-01-01", "9999-12-31"}) {
            assertThat(DatePeriod.parse(value, value))
                    .isEqualTo(new DatePeriod(LocalDate.parse(value), LocalDate.parse(value)));
        }
        assertThat(DatePeriod.parse("0001-01-01", "9999-12-31")).isNotNull();
    }

    @ParameterizedTest
    @MethodSource("invalidMonths")
    void rejectsInvalidSummaryMonth(String year, String month) {
        assertThatThrownBy(() -> DatePeriod.parseMonth(year, month))
                .isInstanceOf(InvalidRequestException.class);
    }

    static Stream<Arguments> invalidMonths() {
        return Stream.concat(
                Stream.of(null, "", "0000", "1", "10000", "+001", "-001", "2026 ", "2026\n", "２０２６")
                        .map(value -> Arguments.of(value, "12")),
                Stream.of(null, "", "0", "01", "13", "+1", "-1", "1 ", "1\n", "１")
                        .map(value -> Arguments.of("2026", value)));
    }

    @Test
    void acceptsTheWholeYearRangeAndDerivesInclusiveCalendarMonthBounds() {
        assertThat(DatePeriod.parseMonth("0001", "1").atDay(1)).isEqualTo(LocalDate.of(1, 1, 1));
        assertThat(DatePeriod.parseMonth("9999", "12").atEndOfMonth()).isEqualTo(LocalDate.of(9999, 12, 31));
        assertThat(DatePeriod.parseMonth("2024", "2").atEndOfMonth()).isEqualTo(LocalDate.of(2024, 2, 29));
        assertThat(DatePeriod.parseMonth("2026", "2").atEndOfMonth()).isEqualTo(LocalDate.of(2026, 2, 28));
        assertThat(DatePeriod.parseMonth("0999", "9")).isEqualTo(YearMonth.of(999, 9));
    }
}
