package dev.fintrack.expenses;

import java.util.List;

public record ExpenseProblem(String type, String title, int status, String detail,
        String instance, String code, List<ExpenseFieldError> errors) {
    public ExpenseProblem {
        errors = List.copyOf(errors);
    }
}
