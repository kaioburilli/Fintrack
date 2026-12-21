package dev.fintrack.expenses;

import java.math.RoundingMode;
import java.util.UUID;

public record ExpenseResponse(UUID id, String description, ExpenseCategory category,
        String amount, String currency, String expenseDate) {
    static ExpenseResponse from(Expense expense) {
        return new ExpenseResponse(expense.getId(), expense.getDescription(), expense.getCategory(),
                expense.getAmount().setScale(2, RoundingMode.UNNECESSARY).toPlainString(),
                "BRL", expense.getExpenseDate().toString());
    }
}
