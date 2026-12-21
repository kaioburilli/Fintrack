package dev.fintrack.expenses;

import java.util.List;

public record ExpenseListResponse(List<ExpenseResponse> items) {
    public ExpenseListResponse {
        items = List.copyOf(items);
    }
}
