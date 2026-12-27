package dev.fintrack.incomes;

import dev.fintrack.expenses.ExpenseValidationException;
import dev.fintrack.expenses.ExpenseFieldError;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

@Component
class IncomeValidator {
    static final ZoneId REFERENCE_ZONE = ZoneId.of("America/Sao_Paulo");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("999999999.99");
    private static final Pattern AMOUNT_FORMAT = Pattern.compile("(0|[1-9][0-9]*)(\\.[0-9]{1,2})?");
    private static final Pattern DATE_FORMAT = Pattern.compile("[0-9]{4}-[0-9]{2}-[0-9]{2}");
    private static final String WHITESPACE = "[\\x{0009}-\\x{000D}\\x{0020}\\x{0085}\\x{00A0}"
            + "\\x{1680}\\x{2000}-\\x{200A}\\x{2028}\\x{2029}\\x{202F}\\x{205F}\\x{3000}]";
    private static final Pattern EDGE_WHITESPACE = Pattern.compile("\\A" + WHITESPACE + "+|" + WHITESPACE + "+\\z");

    private final Clock clock;

    IncomeValidator(Clock clock) {
        this.clock = clock;
    }

    ValidatedIncome validate(CreateIncomeRequest request) {
        LocalDate today = LocalDate.now(clock.withZone(REFERENCE_ZONE));
        List<ExpenseFieldError> errors = new ArrayList<>();
        String description = EDGE_WHITESPACE.matcher(request.description()).replaceAll("");
        if (description.indexOf('\0') >= 0) {
            errors.add(new ExpenseFieldError("description", "DESCRIPTION_INVALID_CHARACTERS",
                    "A descrição não pode conter o caractere U+0000."));
        } else if (description.isEmpty()) {
            errors.add(new ExpenseFieldError("description", "DESCRIPTION_REQUIRED",
                    "Informe uma descrição com pelo menos um caractere após remover os espaços externos."));
        } else if (description.codePointCount(0, description.length()) > 120) {
            errors.add(new ExpenseFieldError("description", "DESCRIPTION_TOO_LONG",
                    "A descrição deve ter no máximo 120 caracteres após remover os espaços externos."));
        }

        IncomeCategory category = null;
        try {
            category = IncomeCategory.valueOf(request.category());
        } catch (IllegalArgumentException exception) {
            errors.add(new ExpenseFieldError("category", "INVALID_CATEGORY",
                    "Selecione uma das categorias disponíveis."));
        }

        BigDecimal amount = validateAmount(request.amount(), errors);
        LocalDate receivedDate = validateDate(request.receivedDate(), today, errors);
        if (!errors.isEmpty()) {
            throw new ExpenseValidationException(errors);
        }
        return new ValidatedIncome(description, category, amount, receivedDate);
    }

    private BigDecimal validateAmount(String text, List<ExpenseFieldError> errors) {
        if (!AMOUNT_FORMAT.matcher(text).matches()) {
            errors.add(new ExpenseFieldError("amount", "INVALID_AMOUNT_FORMAT",
                    "Informe um valor decimal sem sinal e com no máximo duas casas."));
            return null;
        }
        int integerLength = text.contains(".") ? text.indexOf('.') : text.length();
        // Reject oversized integers before constructing an unbounded BigDecimal.
        BigDecimal amount = integerLength > 9 ? null : new BigDecimal(text);
        if (amount == null || amount.signum() <= 0 || amount.compareTo(MAX_AMOUNT) > 0) {
            errors.add(new ExpenseFieldError("amount", "AMOUNT_OUT_OF_RANGE",
                    "O valor deve estar entre 0.01 e 999999999.99 BRL."));
            return null;
        }
        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }

    private LocalDate validateDate(String text, LocalDate today, List<ExpenseFieldError> errors) {
        LocalDate date = null;
        if (DATE_FORMAT.matcher(text).matches()) {
            try {
                date = LocalDate.parse(text);
            } catch (DateTimeParseException exception) {
                // Report calendar and format failures using the same contract code.
            }
        }
        if (date == null || date.getYear() < 1) {
            errors.add(new ExpenseFieldError("receivedDate", "INVALID_DATE",
                    "Informe uma data válida no formato YYYY-MM-DD, com ano entre 0001 e 9999."));
            return null;
        }
        if (date.isAfter(today)) {
            errors.add(new ExpenseFieldError("receivedDate", "FUTURE_DATE",
                    "A data de recebimento não pode ser posterior ao dia atual em America/Sao_Paulo."));
        }
        return date;
    }

    record ValidatedIncome(String description, IncomeCategory category, BigDecimal amount, LocalDate receivedDate) {
    }
}
