package dev.fintrack.expenses;

import dev.fintrack.periods.DatePeriod;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;

import org.springframework.stereotype.Service;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import dev.fintrack.entries.EntryVersion;
import dev.fintrack.entries.EntryEditException;
import dev.fintrack.entries.VersionedRecord;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExpenseService {
    private final ExpenseRepository repository;
    private final ExpenseValidator validator;
    private final EntityManager entityManager;

    ExpenseService(ExpenseRepository repository, ExpenseValidator validator, EntityManager entityManager) {
        this.repository = repository;
        this.validator = validator;
        this.entityManager = entityManager;
    }

    @Transactional
    public ExpenseResponse create(CreateExpenseRequest request) {
        var data = validator.validate(request);
        Expense expense = repository.save(new Expense(data.description(), data.category(), data.amount(), data.expenseDate()));
        return ExpenseResponse.from(expense);
    }

    @Transactional(readOnly = true)
    public VersionedRecord<ExpenseResponse> get(UUID id) {
        var record = repository.findById(id).orElseThrow(() -> new EntryEditException(404));
        return new VersionedRecord<>(ExpenseResponse.from(record),
                EntryVersion.tag("expense", id, record.getVersion()));
    }

    @Transactional
    public ExpenseResponse update(UUID id, CreateExpenseRequest request, String tag) {
        var data = validator.validate(request);
        EntryVersion.require(tag);
        var record = repository.findById(id).orElseThrow(() -> new EntryEditException(404));
        EntryVersion.check(tag, "expense", id, record.getVersion());
        boolean changed = record.replace(data.description(), data.category(), data.amount(), data.expenseDate());
        if (!changed) entityManager.lock(record, LockModeType.OPTIMISTIC_FORCE_INCREMENT);
        entityManager.flush();
        // Transaction interceptor completes the commit before the controller confirms success.
        return ExpenseResponse.from(record);
    }

    @Transactional(readOnly = true)
    public ExpenseListResponse list() {
        return list(null, null);
    }

    @Transactional(readOnly = true)
    public ExpenseListResponse list(String startDate, String endDate) {
        var period = DatePeriod.parse(startDate, endDate);
        var expenses = period == null ? repository.findAllByOrderByExpenseDateDescIdAsc()
                : repository.findAllByExpenseDateBetweenOrderByExpenseDateDescIdAsc(period.startDate(), period.endDate());
        return new ExpenseListResponse(expenses.stream()
                .map(ExpenseResponse::from).toList());
    }

    @Transactional(readOnly = true)
    public ExpenseSummaryResponse summary(YearMonth period) {
        BigDecimal total = repository.sumAmountByExpenseDateBetween(period.atDay(1), period.atEndOfMonth());
        if (total == null) total = BigDecimal.ZERO;
        return new ExpenseSummaryResponse(period.getYear(), period.getMonthValue(),
                total.setScale(2, RoundingMode.UNNECESSARY).toPlainString(), "BRL");
    }
}
