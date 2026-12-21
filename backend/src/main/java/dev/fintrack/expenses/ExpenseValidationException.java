package dev.fintrack.expenses;

import java.util.List;

public class ExpenseValidationException extends RuntimeException {
    private final List<ExpenseFieldError> errors;

    public ExpenseValidationException(List<ExpenseFieldError> errors) {
        super("Corrija os campos indicados e tente novamente.");
        this.errors = List.copyOf(errors);
    }

    public List<ExpenseFieldError> getErrors() {
        return errors;
    }
}
