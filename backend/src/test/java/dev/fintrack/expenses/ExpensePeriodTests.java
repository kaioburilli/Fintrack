package dev.fintrack.expenses;

import java.time.LocalDate;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class ExpensePeriodTests {
    // AC-FP-04/06/07: invalid intervals must never reach persistence.
    @ParameterizedTest
    @MethodSource("invalidPeriods")
    void rejectsInvalidPeriodsBeforeAccessingPersistence(String start, String end) {
        var repository = mock(ExpenseRepository.class);
        var service = new ExpenseService(repository, mock(ExpenseValidator.class));
        assertThatThrownBy(() -> service.list(start, end)).isInstanceOf(InvalidExpenseRequestException.class);
        verifyNoInteractions(repository);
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
        assertThat(ExpensePeriod.parse(null, null)).isNull();
        for (String value : new String[] {"0001-01-01", "2024-02-29", "2099-01-01", "9999-12-31"}) {
            assertThat(ExpensePeriod.parse(value, value))
                    .isEqualTo(new ExpensePeriod(LocalDate.parse(value), LocalDate.parse(value)));
        }
        assertThat(ExpensePeriod.parse("0001-01-01", "9999-12-31")).isNotNull();
    }
}
