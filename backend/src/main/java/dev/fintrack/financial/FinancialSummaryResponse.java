package dev.fintrack.financial;

public record FinancialSummaryResponse(int year, int month, String incomeTotal,
        String expenseTotal, String balance, String currency) { }
