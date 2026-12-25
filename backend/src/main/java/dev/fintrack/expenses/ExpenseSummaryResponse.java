package dev.fintrack.expenses;

public record ExpenseSummaryResponse(int year, int month, String totalAmount, String currency) { }
