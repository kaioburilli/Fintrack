package dev.fintrack;

import java.util.List;
import java.util.Map;

import dev.fintrack.expenses.Expense;
import dev.fintrack.expenses.ExpenseRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.RestTestClient;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@Import({TestcontainersConfiguration.class, ExpenseTestClockConfiguration.class})
@AutoConfigureRestTestClient
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ExpenseFailureTests {
    @MockitoBean
    private ExpenseRepository repository;

    @Autowired
    private RestTestClient client;

    @Autowired
    private JsonMapper mapper;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void returnsServiceUnavailableWithoutLeakingStorageDetails() {
        var failure = new DataAccessResourceFailureException("private jdbc:postgresql://internal password=secret SQL");
        when(repository.save(any(Expense.class))).thenThrow(failure);
        when(repository.findAllByOrderByExpenseDateDescIdAsc()).thenThrow(failure);
        when(repository.findAllByExpenseDateBetweenOrderByExpenseDateDescIdAsc(any(), any())).thenThrow(failure);
        assertFailures(503, "SERVICE_UNAVAILABLE", "service-unavailable");
    }

    @Test
    void returnsInternalErrorWithoutLeakingUnexpectedFailureDetails() {
        var failure = new IllegalStateException("private SQL stack trace password=secret");
        when(repository.save(any(Expense.class))).thenThrow(failure);
        when(repository.findAllByOrderByExpenseDateDescIdAsc()).thenThrow(failure);
        when(repository.findAllByExpenseDateBetweenOrderByExpenseDateDescIdAsc(any(), any())).thenThrow(failure);
        assertFailures(500, "INTERNAL_ERROR", "internal-error");
    }

    private void assertFailures(int status, String code, String type) {
        for (var response : List.of(client.get().uri("/api/v1/expenses").exchange(),
                client.get().uri("/api/v1/expenses?startDate=2026-11-01&endDate=2026-11-30").exchange(),
                client.post().uri("/api/v1/expenses").contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("description", "Despesa fictícia", "category", "OUTROS", "amount", "35.90",
                                "expenseDate", "2026-12-19")).exchange())) {
            response.expectStatus().isEqualTo(status)
                    .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                    .expectHeader().valueEquals("Cache-Control", "no-store")
                    .expectBody(String.class).value(body -> {
                        assertThat(body).doesNotContain("private", "jdbc:", "password", "secret", "SQL", "stack");
                        var problem = mapper.readTree(body);
                        assertThat(problem.propertyNames()).containsExactlyInAnyOrder(
                                "type", "title", "status", "detail", "instance", "code", "errors");
                        assertThat(problem.get("status").intValue()).isEqualTo(status);
                        assertThat(problem.get("type").stringValue()).isEqualTo("urn:fintrack:problem:" + type);
                        assertThat(problem.get("code").stringValue()).isEqualTo(code);
                        assertThat(problem.get("instance").stringValue()).isEqualTo("/api/v1/expenses");
                        assertThat(problem.get("errors").size()).isZero();
                    });
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM expenses", Long.class)).isZero();
    }
}
