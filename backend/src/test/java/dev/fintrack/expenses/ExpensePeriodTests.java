package dev.fintrack.expenses;

import dev.fintrack.validation.InvalidRequestException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class ExpensePeriodTests {
    @ParameterizedTest
    @CsvSource({",2026-11-30", "2026-11-01,", "2026-12-01,2026-11-01",
            "2026-02-29,2026-11-30", "0000-01-01,9999-12-31"})
    void rejectsInvalidPeriodsBeforeAccessingPersistence(String start, String end) {
        var repository = mock(ExpenseRepository.class);
        var service = new ExpenseService(repository, mock(ExpenseValidator.class), mock(EntityManager.class));
        assertThatThrownBy(() -> service.list(start, end)).isInstanceOf(InvalidRequestException.class);
        verifyNoInteractions(repository);
    }
}
