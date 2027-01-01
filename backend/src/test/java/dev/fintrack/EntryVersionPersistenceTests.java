package dev.fintrack;

import java.util.Map;
import java.util.UUID;
import dev.fintrack.expenses.CreateExpenseRequest;
import dev.fintrack.expenses.ExpenseResponse;
import dev.fintrack.expenses.ExpenseService;
import dev.fintrack.incomes.CreateIncomeRequest;
import dev.fintrack.incomes.IncomeResponse;
import dev.fintrack.incomes.IncomeService;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers
class EntryVersionPersistenceTests {
    @Container static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse("postgres:18"));

    @Test
    void upgradesPopulatedV2PreservesBothTypesAndKeepsEditsAfterRestart() {
        Flyway.configure().dataSource(POSTGRES.getJdbcUrl(),POSTGRES.getUsername(),POSTGRES.getPassword()).target("2").load().migrate();
        var jdbc=new JdbcTemplate(new DriverManagerDataSource(POSTGRES.getJdbcUrl(),POSTGRES.getUsername(),POSTGRES.getPassword()));
        UUID expenseId=UUID.randomUUID(), incomeId=UUID.randomUUID();
        jdbc.update("INSERT INTO expenses VALUES (?, 'Despesa preservada', 'OUTROS', 0.10, DATE '2026-12-01')",expenseId);
        jdbc.update("INSERT INTO incomes VALUES (?, 'Receita preservada', 'SALARIO', 0.20, DATE '2026-12-01')",incomeId);
        Map<String,Object> oldExpense=jdbc.queryForMap("SELECT * FROM expenses"), oldIncome=jdbc.queryForMap("SELECT * FROM incomes");
        ExpenseResponse expense;
        IncomeResponse income;
        String expenseTag,incomeTag;
        try(var context=start()) {
            assertThat(context.getBean(Flyway.class).info().applied()).hasSize(3);
            assertThat(context.getBean(Flyway.class).info().applied()[2].getScript()).isEqualTo("V3__add_entry_versions.sql");
            for(String type: new String[]{"expenses","incomes"}) {
                var row=jdbc.queryForMap("SELECT * FROM "+type);
                assertThat(row.remove("version")).isEqualTo(0L);
                assertThat(row).isEqualTo(type.equals("expenses")?oldExpense:oldIncome);
                assertThatThrownBy(()->jdbc.update("UPDATE "+type+" SET version=-1")).isInstanceOf(DataIntegrityViolationException.class);
                assertThat(jdbc.queryForObject("SELECT count(*) FROM pg_indexes WHERE tablename=? AND indexname=?",Long.class,type,"ix_"+type+"_date_id")).isEqualTo(1);
            }
            var expenses=context.getBean(ExpenseService.class); var incomes=context.getBean(IncomeService.class);
            expense=expenses.update(expenseId,new CreateExpenseRequest("Editada", "ALIMENTACAO", "0.30", "2026-11-30"),expenses.get(expenseId).etag());
            income=incomes.update(incomeId,new CreateIncomeRequest("Editada", "FREELANCE", "0.40", "2026-11-30"),incomes.get(incomeId).etag());
            expenseTag=expenses.get(expenseId).etag(); incomeTag=incomes.get(incomeId).etag();
        }
        try(var context=start()) {
            assertThat(context.getBean(ExpenseService.class).get(expenseId).body()).isEqualTo(expense);
            assertThat(context.getBean(IncomeService.class).get(incomeId).body()).isEqualTo(income);
            assertThat(context.getBean(ExpenseService.class).get(expenseId).etag()).isEqualTo(expenseTag);
            assertThat(context.getBean(IncomeService.class).get(incomeId).etag()).isEqualTo(incomeTag);
            assertThat(context.getBean(Flyway.class).migrate().migrationsExecuted).isZero();
            assertThat(jdbc.queryForObject("SELECT version FROM expenses",Long.class)).isEqualTo(1);
            assertThat(jdbc.queryForObject("SELECT version FROM incomes",Long.class)).isEqualTo(1);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM expenses",Long.class)).isEqualTo(1);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM incomes",Long.class)).isEqualTo(1);
        }
    }
    ConfigurableApplicationContext start() {
        return new SpringApplicationBuilder(FintrackApplication.class,ExpenseTestClockConfiguration.class).run(
            "--server.port=0","--spring.main.banner-mode=off","--spring.datasource.url="+POSTGRES.getJdbcUrl(),
            "--spring.datasource.username="+POSTGRES.getUsername(),"--spring.datasource.password="+POSTGRES.getPassword());
    }
}
