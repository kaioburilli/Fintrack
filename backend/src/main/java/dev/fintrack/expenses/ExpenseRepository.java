package dev.fintrack.expenses;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExpenseRepository extends JpaRepository<Expense, UUID> {
    List<Expense> findAllByOrderByExpenseDateDescIdAsc();
    List<Expense> findAllByExpenseDateBetweenOrderByExpenseDateDescIdAsc(LocalDate startDate, LocalDate endDate);

    @Query("select sum(e.amount) from Expense e where e.expenseDate between :startDate and :endDate")
    BigDecimal sumAmountByExpenseDateBetween(@Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
}
