package dev.fintrack.expenses;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExpenseService {
    private final ExpenseRepository repository;
    private final ExpenseValidator validator;

    ExpenseService(ExpenseRepository repository, ExpenseValidator validator) {
        this.repository = repository;
        this.validator = validator;
    }

    @Transactional
    public ExpenseResponse create(CreateExpenseRequest request) {
        var data = validator.validate(request);
        Expense expense = repository.save(new Expense(data.description(), data.category(), data.amount(), data.expenseDate()));
        return ExpenseResponse.from(expense);
    }

    @Transactional(readOnly = true)
    public ExpenseListResponse list() {
        return list(null, null);
    }

    @Transactional(readOnly = true)
    public ExpenseListResponse list(String startDate, String endDate) {
        var period = ExpensePeriod.parse(startDate, endDate);
        var expenses = period == null ? repository.findAllByOrderByExpenseDateDescIdAsc()
                : repository.findAllByExpenseDateBetweenOrderByExpenseDateDescIdAsc(period.startDate(), period.endDate());
        return new ExpenseListResponse(expenses.stream()
                .map(ExpenseResponse::from).toList());
    }
}
