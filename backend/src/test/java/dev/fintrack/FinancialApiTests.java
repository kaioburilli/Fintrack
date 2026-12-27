package dev.fintrack;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

@Import({TestcontainersConfiguration.class, ExpenseTestClockConfiguration.class})
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class FinancialApiTests {
    private static final String PATH = "/api/v1/financial-summary";
    private final HttpClient client = HttpClient.newHttpClient();
    @Value("${local.server.port}") private int port;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private JsonMapper mapper;

    @BeforeEach
    void clearIsolatedDatabase() {
        jdbc.update("DELETE FROM incomes");
        jdbc.update("DELETE FROM expenses");
    }

    @Test
    void emptyIncomeOnlyExpenseOnlyPositiveNegativeAndZeroAreExact() throws Exception {
        summary("2026", "12", "0.00", "0.00", "0.00");
        seed("incomes", "2026-12-01", "100.00");
        summary("2026", "12", "100.00", "0.00", "100.00");
        seed("expenses", "2026-12-31", "35.90");
        summary("2026", "12", "100.00", "35.90", "64.10");
        seed("expenses", "2026-12-15", "64.10");
        summary("2026", "12", "100.00", "100.00", "0.00");
        jdbc.update("DELETE FROM incomes");
        summary("2026", "12", "0.00", "100.00", "-100.00");
        seed("incomes", "2026-12-01", "50.00");
        summary("2026", "12", "50.00", "100.00", "-50.00");
    }

    @Test
    void sumsEveryRowWithoutJoinMultiplicationAndPreservesCentsAndUnboundedTotals() throws Exception {
        seed("incomes", "2026-12-01", "0.10");
        seed("incomes", "2026-12-01", "0.20");
        summary("2026", "12", "0.30", "0.00", "0.30");
        seed("expenses", "2026-12-01", "0.10");
        seed("expenses", "2026-12-02", "0.20");
        summary("2026", "12", "0.30", "0.30", "0.00");
        seed("incomes", "2026-12-03", "999999999.99");
        seed("incomes", "2026-12-04", "999999999.99");
        summary("2026", "12", "2000000000.28", "0.30", "1999999999.98");
        // Legal individual rows whose aggregate exceeds JavaScript's exact integer cents.
        jdbc.update("""
                INSERT INTO incomes (id, description, category, amount, received_date)
                SELECT gen_random_uuid(), 'Total longo fictício', 'OUTROS', 999999999.99, DATE '2026-11-01'
                FROM generate_series(1, 100000)
                """);
        summary("2026", "11", "99999999999000.00", "0.00", "99999999999000.00");
    }

    @Test
    void handlesAdjacentMonthsLeapFebruaryYearTurnAndExtremeYears() throws Exception {
        for (String date : List.of("2024-01-31", "2024-02-01", "2024-02-29", "2024-03-01",
                "2025-02-01", "2025-02-28", "2025-03-01", "2026-12-31", "2027-01-01",
                "0001-01-01", "9999-12-31")) {
            seed("incomes", date, "1.00");
            seed("expenses", date, "0.10");
        }
        summary("2024", "2", "2.00", "0.20", "1.80");
        summary("2025", "2", "2.00", "0.20", "1.80");
        summary("2026", "12", "1.00", "0.10", "0.90");
        summary("2027", "1", "1.00", "0.10", "0.90");
        summary("0001", "1", "1.00", "0.10", "0.90");
        summary("9999", "12", "1.00", "0.10", "0.90");
        summary("2099", "5", "0.00", "0.00", "0.00");
    }

    @Test
    void rejectsAmbiguousQueriesAndGetBodiesWithTheCorrectProblemPath() throws Exception {
        for (String query : List.of("", "?", "?year=2026", "?month=12", "?year=&month=12",
                "?year=2026&month", "?year=2026&month=12&month=12", "?year=2026&month=12&sort=id",
                "?year=2026&month=01", "?year=0000&month=1", "?year=2026&month=13",
                "?Year=2026&month=12", "?year=2026%20&month=12", "?year=2026&month=%2B1")) {
            var response = get(query, null);
            assertThat(response.statusCode()).as(query).isEqualTo(400);
            var problem = mapper.readTree(response.body());
            assertThat(problem.get("instance").stringValue()).isEqualTo(PATH);
            assertThat(problem.get("code").stringValue()).isEqualTo("INVALID_REQUEST");
            assertThat(problem.get("errors").size()).isZero();
            assertThat(response.headers().firstValue("Cache-Control")).contains("no-store");
        }
        assertThat(get("?year=2026&month=12", "{}").statusCode()).isEqualTo(400);
    }

    @Test
    void observesOneStatementSnapshotWhenAnExpenseCommitsWhileTheIncomeAggregateWaits() throws Exception {
        seed("incomes", "2026-12-01", "100.00");
        seed("expenses", "2026-12-01", "35.90");
        // A test-only blocking view makes the interleaving deterministic. The
        // live schema is restored even on failure, only inside Testcontainers.
        try (var connection = jdbc.getDataSource().getConnection(); var lock = connection.createStatement()) {
            lock.execute("SELECT pg_advisory_lock(50005)");
            jdbc.execute("ALTER TABLE incomes RENAME TO snapshot_incomes");
            jdbc.execute("""
                    CREATE VIEW incomes AS SELECT i.* FROM snapshot_incomes i
                    CROSS JOIN (SELECT pg_advisory_xact_lock(50005)) blocker
                    """);
            var pending = CompletableFuture.supplyAsync(() -> {
                try { return get("?year=2026&month=12", null); }
                catch (Exception exception) { throw new RuntimeException(exception); }
            });
            try {
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
                boolean waiting = false;
                while (System.nanoTime() < deadline) {
                    waiting = Boolean.TRUE.equals(jdbc.queryForObject("""
                            SELECT EXISTS (SELECT 1 FROM pg_stat_activity
                            WHERE wait_event = 'advisory' AND query LIKE '%income_total%')
                            """, Boolean.class));
                    if (waiting) break;
                    Thread.sleep(25);
                }
                assertThat(waiting).isTrue();
                seed("expenses", "2026-12-02", "10.00");
            } finally {
                lock.execute("SELECT pg_advisory_unlock(50005)");
                var response = pending.get(15, TimeUnit.SECONDS);
                assertThat(response.statusCode()).isEqualTo(200);
                var body = mapper.readTree(response.body());
                assertThat(body.get("expenseTotal").stringValue()).isEqualTo("35.90");
                assertThat(body.get("balance").stringValue()).isEqualTo("64.10");
            }
        } finally {
            jdbc.execute("DROP VIEW IF EXISTS incomes");
            jdbc.execute("ALTER TABLE snapshot_incomes RENAME TO incomes");
        }
        summary("2026", "12", "100.00", "45.90", "54.10");
    }

    private void seed(String table, String date, String amount) {
        String column = table.equals("incomes") ? "received_date" : "expense_date";
        jdbc.update("INSERT INTO " + table + " (id, description, category, amount, " + column + ") VALUES (?, ?, ?, ?, ?)",
                UUID.randomUUID(), "Fictício", "OUTROS", new BigDecimal(amount), LocalDate.parse(date));
    }

    private HttpResponse<String> get(String query, String body) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + PATH + query))
                .timeout(Duration.ofSeconds(25))
                .method("GET", body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body))
                .build(), HttpResponse.BodyHandlers.ofString());
    }

    private void summary(String year, String month, String income, String expense, String balance) throws Exception {
        var response = get("?year=" + year + "&month=" + month, null);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        assertThat(response.headers().firstValue("Cache-Control")).contains("no-store");
        assertThat(response.headers().firstValue("Content-Type")).hasValueSatisfying(v -> assertThat(v).startsWith("application/json"));
        var body = mapper.readTree(response.body());
        assertThat(body.propertyNames()).containsExactlyInAnyOrder("year", "month", "incomeTotal", "expenseTotal", "balance", "currency");
        assertThat(body.get("year").intValue()).isEqualTo(Integer.parseInt(year));
        assertThat(body.get("month").intValue()).isEqualTo(Integer.parseInt(month));
        assertThat(body.get("incomeTotal").stringValue()).isEqualTo(income);
        assertThat(body.get("expenseTotal").stringValue()).isEqualTo(expense);
        assertThat(body.get("balance").stringValue()).isEqualTo(balance);
        assertThat(body.get("currency").stringValue()).isEqualTo("BRL");
    }
}
