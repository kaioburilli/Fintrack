package dev.fintrack;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import dev.fintrack.expenses.CreateExpenseRequest;
import dev.fintrack.expenses.ExpenseResponse;
import dev.fintrack.expenses.ExpenseService;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers
class ExpensePersistenceTests {
    // JUnit owns this container so closing either application context cannot
    // destroy the database used to verify persistence across service restarts.
    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse("postgres:18"));

    @Test
    void migratesOnceEnforcesConstraintsAndKeepsExpensesAcrossServiceRestarts() {
        List<ExpenseResponse> beforeRestart;
        try (var context = startApplication()) {
            var jdbc = context.getBean(JdbcTemplate.class);
            var flyway = context.getBean(Flyway.class);
            assertThat(context.getEnvironment().getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
            assertThat(context.getEnvironment().getProperty("server.address")).isEqualTo("127.0.0.1");
            assertThat(flyway.info().applied()).hasSize(3);
            assertThat(flyway.info().applied()[0].getScript()).isEqualTo("V1__create_expenses.sql");
            assertThat(flyway.getConfiguration().isCleanDisabled()).isTrue();
            assertThat(flyway.getConfiguration().isBaselineOnMigrate()).isFalse();
            assertThat(flyway.migrate().migrationsExecuted).isZero();
            verifySchema(jdbc);

            var service = context.getBean(ExpenseService.class);
            service.create(new CreateExpenseRequest("Primeira", "ALIMENTACAO", "0.10", "2026-12-17"));
            service.create(new CreateExpenseRequest("Segunda", "TRANSPORTE", "0.20", "2026-12-19"));
            service.create(new CreateExpenseRequest("Limite", "OUTROS", "999999999.99", "2026-12-19"));
            beforeRestart = service.list().items();
            assertThat(beforeRestart).hasSize(3);
            assertThat(service.summary(YearMonth.of(2026, 12)).totalAmount()).isEqualTo("1000000000.29");
            verifyConstraints(jdbc, beforeRestart.getFirst().id());
            assertThat(jdbc.queryForObject("SELECT count(*) FROM expenses", Long.class)).isEqualTo(3);
        }

        try (var restarted = startApplication()) {
            assertThat(restarted.getBean(ExpenseService.class).list().items()).isEqualTo(beforeRestart);
            assertThat(restarted.getBean(ExpenseService.class).summary(YearMonth.of(2026, 12)).totalAmount())
                    .isEqualTo("1000000000.29");
            assertThat(restarted.getBean(Flyway.class).info().applied()).hasSize(3);
            assertThat(restarted.getBean(JdbcTemplate.class).queryForObject(
                    "SELECT count(*) FROM flyway_schema_history WHERE version = '1' AND success", Long.class)).isEqualTo(1);
        }
    }

    private ConfigurableApplicationContext startApplication() {
        // Command-line properties deliberately override every local datasource
        // default. Values come only from this isolated Testcontainers instance.
        return new SpringApplicationBuilder(FintrackApplication.class, ExpenseTestClockConfiguration.class)
                .run("--server.port=0", "--spring.main.banner-mode=off",
                        "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
                        "--spring.datasource.username=" + POSTGRES.getUsername(),
                        "--spring.datasource.password=" + POSTGRES.getPassword());
    }

    private void verifySchema(JdbcTemplate jdbc) {
        var monetaryColumn = jdbc.queryForMap("""
                SELECT data_type, numeric_precision, numeric_scale FROM information_schema.columns
                WHERE table_schema = 'public' AND table_name = 'expenses' AND column_name = 'amount'
                """);
        assertThat(monetaryColumn.get("data_type")).isEqualTo("numeric");
        assertThat(((Number) monetaryColumn.get("numeric_precision")).intValue()).isEqualTo(11);
        assertThat(((Number) monetaryColumn.get("numeric_scale")).intValue()).isEqualTo(2);
        assertThat(jdbc.queryForObject("""
                SELECT data_type FROM information_schema.columns
                WHERE table_schema = 'public' AND table_name = 'expenses' AND column_name = 'expense_date'
                """, String.class)).isEqualTo("date");
        assertThat(jdbc.queryForObject("""
                SELECT indexdef FROM pg_indexes WHERE schemaname = 'public'
                AND tablename = 'expenses' AND indexname = 'ix_expenses_date_id'
                """, String.class)).contains("expense_date DESC", "id");
    }

    private void verifyConstraints(JdbcTemplate jdbc, UUID existingId) {
        String insert = "INSERT INTO expenses (id, description, category, amount, expense_date) VALUES (?, ?, ?, ?, ?)";
        LocalDate date = LocalDate.of(2026, 12, 19);
        List<Object[]> invalidRows = List.of(
                new Object[] {UUID.randomUUID(), null, "OUTROS", new BigDecimal("1.00"), date},
                new Object[] {UUID.randomUUID(), "", "OUTROS", new BigDecimal("1.00"), date},
                new Object[] {UUID.randomUUID(), "a".repeat(121), "OUTROS", new BigDecimal("1.00"), date},
                new Object[] {UUID.randomUUID(), "Fictícia", "INVALID", new BigDecimal("1.00"), date},
                new Object[] {UUID.randomUUID(), "Fictícia", "OUTROS", BigDecimal.ZERO, date},
                new Object[] {UUID.randomUUID(), "Fictícia", "OUTROS", new BigDecimal("-1.00"), date},
                new Object[] {UUID.randomUUID(), "Fictícia", "OUTROS", new BigDecimal("1000000000.00"), date},
                new Object[] {UUID.randomUUID(), "Fictícia", "OUTROS", new BigDecimal("1.00"), null},
                new Object[] {existingId, "Fictícia", "OUTROS", new BigDecimal("1.00"), date});
        for (Object[] row : invalidRows) {
            assertThatThrownBy(() -> jdbc.update(insert, row)).isInstanceOf(DataIntegrityViolationException.class);
        }
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO expenses (id, description, category, amount, expense_date)
                VALUES (?, 'Fictícia', 'OUTROS', 1.00, DATE '0001-01-01 BC')
                """, UUID.randomUUID())).isInstanceOf(DataIntegrityViolationException.class);
    }
}
