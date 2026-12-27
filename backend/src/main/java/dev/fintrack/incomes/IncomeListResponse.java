package dev.fintrack.incomes;


import java.util.List;

public record IncomeListResponse(List<IncomeResponse> items) {
    public IncomeListResponse {
        items = List.copyOf(items);
    }
}
