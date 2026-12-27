package dev.fintrack.financial;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class FinancialSummaryRepository {
    private final JdbcTemplate jdbc;

    FinancialSummaryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Independent scalar subqueries avoid multiplying rows. One PostgreSQL
    // statement gives both sums the same READ COMMITTED statement snapshot.
    public Totals totals(LocalDate start, LocalDate end) {
        return jdbc.queryForObject("""
                SELECT
                  (SELECT COALESCE(SUM(amount), 0) FROM incomes
                   WHERE received_date BETWEEN ? AND ?) AS income_total,
                  (SELECT COALESCE(SUM(amount), 0) FROM expenses
                   WHERE expense_date BETWEEN ? AND ?) AS expense_total
                """, (row, index) -> new Totals(row.getBigDecimal("income_total"),
                        row.getBigDecimal("expense_total")), start, end, start, end);
    }

    public record Totals(BigDecimal income, BigDecimal expense) { }
}
