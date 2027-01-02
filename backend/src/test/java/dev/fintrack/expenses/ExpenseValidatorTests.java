package dev.fintrack.expenses;

import dev.fintrack.validation.RequestValidationException;
import dev.fintrack.validation.FieldError;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class ExpenseValidatorTests {
    private final ExpenseValidator validator = new ExpenseValidator(
            Clock.fixed(Instant.parse("2026-12-20T02:59:59Z"), ZoneOffset.UTC));

    @Test
    void trimsTheSpecifiedUnicodeWhitespaceAndPreservesInternalText() {
        String edges = "\t\n\u000B\f\r \u0085\u00A0\u1680\u2000\u2001\u2002\u2003"
                + "\u2004\u2005\u2006\u2007\u2008\u2009\u200A\u2028\u2029\u202F\u205F\u3000";
        var expense = validator.validate(request(edges + "Café  da\u00A0manhã" + edges, "35.90", "2026-12-19"));
        assertThat(expense.description()).isEqualTo("Café  da\u00A0manhã");
        assertThatThrownBy(() -> validator.validate(request(edges, "1", "2026-12-19")))
                .isInstanceOf(RequestValidationException.class);
        // U+001C and U+FEFF are not in the approved trim set.
        assertThat(validator.validate(request("\u001CA\uFEFF", "1", "2026-12-19")).description())
                .isEqualTo("\u001CA\uFEFF");
    }

    @ParameterizedTest
    @ValueSource(strings = {"A", "á", "😀"})
    void acceptsOneAnd120CodePointsAfterTrim(String character) {
        assertThat(validator.validate(request("  " + character + "  ", "1", "2026-12-19")).description())
                .isEqualTo(character);
        String maximum = character.repeat(120);
        assertThat(validator.validate(request("  " + maximum + "\u00A0", "1", "2026-12-19")).description())
                .isEqualTo(maximum);
    }

    @Test
    void countsCodePointsWithoutUnicodeNormalization() {
        String decomposed = "e\u0301".repeat(60);
        assertThat(validator.validate(request(decomposed, "1", "2026-12-19")).description()).isEqualTo(decomposed);
        assertError(request(decomposed + "a", "1", "2026-12-19"), "description", "DESCRIPTION_TOO_LONG");
    }

    @ParameterizedTest
    @MethodSource("invalidDescriptions")
    void rejectsInvalidDescriptions(String description, String code) {
        assertError(request(description, "1", "2026-12-19"), "description", code);
    }

    static Stream<Arguments> invalidDescriptions() {
        return Stream.of(Arguments.of("", "DESCRIPTION_REQUIRED"),
                Arguments.of(" \t\u00A0", "DESCRIPTION_REQUIRED"),
                Arguments.of("a".repeat(121), "DESCRIPTION_TOO_LONG"),
                Arguments.of("😀".repeat(121), "DESCRIPTION_TOO_LONG"),
                Arguments.of("a\0b", "DESCRIPTION_INVALID_CHARACTERS"));
    }

    @ParameterizedTest
    @EnumSource(ExpenseCategory.class)
    void acceptsAllPredefinedCategories(ExpenseCategory category) {
        var result = validator.validate(new CreateExpenseRequest("Despesa", category.name(), "1", "2026-12-19"));
        assertThat(result.category()).isEqualTo(category);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "outros", "ALIMENTACAO ", " SAUDE", "VIAGEM"})
    void rejectsUnknownOrModifiedCategoryCodes(String category) {
        assertError(new CreateExpenseRequest("Despesa", category, "1", "2026-12-19"), "category", "INVALID_CATEGORY");
    }

    @ParameterizedTest
    @CsvSource({"0.01,0.01", "0.1,0.10", "0.10,0.10", "0.20,0.20", "1,1.00", "35.9,35.90",
            "35.90,35.90", "999999999,999999999.00", "999999999.99,999999999.99"})
    void preservesExactAmountsAndOnlyPadsValidDecimalPlaces(String input, String output) {
        var result = validator.validate(request("Despesa", input, "2026-12-19"));
        assertThat(result.amount().scale()).isEqualTo(2);
        assertThat(result.amount().toPlainString()).isEqualTo(output);
    }

    @ParameterizedTest
    @MethodSource("invalidAmounts")
    void rejectsAmountsWithoutRounding(String amount, String code) {
        assertError(request("Despesa", amount, "2026-12-19"), "amount", code);
    }

    static Stream<Arguments> invalidAmounts() {
        return Stream.concat(
                Stream.of("", "-1", "+1", "1.001", "1.230", "0.001", "01.00", "00.01", "1e2",
                        "35,90", " 35.90", "35.90 ", "35.90\n", "35.90\u00A0", "1.", ".1", "NaN", "Infinity")
                        .map(value -> Arguments.of(value, "INVALID_AMOUNT_FORMAT")),
                Stream.of("0", "0.0", "0.00", "1000000000", "1000000000.00", "9".repeat(1000))
                        .map(value -> Arguments.of(value, "AMOUNT_OUT_OF_RANGE")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0001-01-01", "2024-02-29", "2026-12-19"})
    void acceptsValidCalendarDaysThroughToday(String date) {
        assertThat(validator.validate(request("Despesa", "1", date)).expenseDate()).isEqualTo(LocalDate.parse(date));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "0000-01-01", "2026-02-29", "2026-04-31", "2026-13-01", "2026-00-01",
            "2026-01-00", "2026-1-01", "20/12/2026", "2026-12-19T00:00:00Z", "2026-12-19\n",
            "2026-12-19 ", "10000-01-01", "+2026-12-19"})
    void rejectsMalformedOrImpossibleDates(String date) {
        assertError(request("Despesa", "1", date), "expenseDate", "INVALID_DATE");
    }

    @Test
    void usesSaoPauloDayBoundaryRegardlessOfTheInjectedClockZone() {
        assertError(request("Despesa", "1", "2026-12-20"), "expenseDate", "FUTURE_DATE");
        var midnight = new ExpenseValidator(Clock.fixed(Instant.parse("2026-12-20T03:00:00Z"), ZoneId.of("Asia/Tokyo")));
        assertThat(midnight.validate(request("Despesa", "1", "2026-12-20")).expenseDate())
                .isEqualTo(LocalDate.of(2026, 12, 20));
    }

    @Test
    void aggregatesDomainErrorsWithoutCallingTheRepository() {
        ExpenseRepository repository = mock(ExpenseRepository.class);
        ExpenseService service = new ExpenseService(repository, validator, org.mockito.Mockito.mock(jakarta.persistence.EntityManager.class));
        var failure = assertThrows(RequestValidationException.class,
                () -> service.create(new CreateExpenseRequest(" ", "INVALID", "1.230", "2026-12-20")));
        assertThat(failure.getErrors()).extracting(FieldError::field)
                .containsExactly("description", "category", "amount", "expenseDate");
        verifyNoInteractions(repository);
    }

    private CreateExpenseRequest request(String description, String amount, String date) {
        return new CreateExpenseRequest(description, "OUTROS", amount, date);
    }

    private void assertError(CreateExpenseRequest request, String field, String code) {
        var failure = assertThrows(RequestValidationException.class, () -> validator.validate(request));
        assertThat(failure.getErrors()).singleElement().satisfies(error -> {
            assertThat(error.field()).isEqualTo(field);
            assertThat(error.code()).isEqualTo(code);
            assertThat(error.message()).isEqualTo(switch (code) {
                case "DESCRIPTION_INVALID_CHARACTERS" -> "A descrição não pode conter o caractere U+0000.";
                case "DESCRIPTION_REQUIRED" -> "Informe uma descrição com pelo menos um caractere após remover os espaços externos.";
                case "DESCRIPTION_TOO_LONG" -> "A descrição deve ter no máximo 120 caracteres após remover os espaços externos.";
                case "INVALID_CATEGORY" -> "Selecione uma das categorias disponíveis.";
                case "INVALID_AMOUNT_FORMAT" -> "Informe um valor decimal sem sinal e com no máximo duas casas.";
                case "AMOUNT_OUT_OF_RANGE" -> "O valor deve estar entre 0.01 e 999999999.99 BRL.";
                case "INVALID_DATE" -> "Informe uma data válida no formato YYYY-MM-DD, com ano entre 0001 e 9999.";
                case "FUTURE_DATE" -> "A data da despesa não pode ser posterior ao dia atual em America/Sao_Paulo.";
                default -> throw new AssertionError("Unexpected field error code: " + code);
            });
        });
    }
}
