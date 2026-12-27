package dev.fintrack.incomes;


import java.math.RoundingMode;
import java.util.UUID;

public record IncomeResponse(UUID id, String description, IncomeCategory category,
        String amount, String currency, String receivedDate) {
    static IncomeResponse from(Income income) {
        return new IncomeResponse(income.getId(), income.getDescription(), income.getCategory(),
                income.getAmount().setScale(2, RoundingMode.UNNECESSARY).toPlainString(),
                "BRL", income.getReceivedDate().toString());
    }
}
