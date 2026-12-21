package dev.fintrack.expenses;

import java.util.List;
import java.time.LocalDate;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ExpenseRepository extends JpaRepository<Expense, UUID> {
    List<Expense> findAllByOrderByExpenseDateDescIdAsc();
    List<Expense> findAllByExpenseDateBetweenOrderByExpenseDateDescIdAsc(LocalDate startDate, LocalDate endDate);
}
