package dev.fintrack.expenses;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "expenses")
public class Expense {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Version
    @Column(nullable = false)
    private long version;

    @Column(nullable = false, length = 120)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ExpenseCategory category;

    @Column(nullable = false, precision = 11, scale = 2)
    private BigDecimal amount;

    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;

    protected Expense() {
    }

    Expense(String description, ExpenseCategory category, BigDecimal amount, LocalDate expenseDate) {
        this.description = description;
        this.category = category;
        this.amount = amount;
        this.expenseDate = expenseDate;
    }

    public UUID getId() {
        return id;
    }

    public long getVersion() {
        return version;
    }

    boolean replace(String description, ExpenseCategory category, BigDecimal amount, LocalDate date) {
        boolean changed = !this.description.equals(description) || this.category != category
                || this.amount.compareTo(amount) != 0 || !this.expenseDate.equals(date);
        this.description = description;
        this.category = category;
        this.amount = amount;
        this.expenseDate = date;
        return changed;
    }

    public String getDescription() {
        return description;
    }

    public ExpenseCategory getCategory() {
        return category;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getExpenseDate() {
        return expenseDate;
    }
}
