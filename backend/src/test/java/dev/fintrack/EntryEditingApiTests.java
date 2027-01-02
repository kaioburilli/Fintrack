package dev.fintrack;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import dev.fintrack.expenses.CreateExpenseRequest;
import dev.fintrack.expenses.Expense;
import dev.fintrack.expenses.ExpenseService;
import dev.fintrack.incomes.CreateIncomeRequest;
import dev.fintrack.incomes.Income;
import dev.fintrack.incomes.IncomeService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.OptimisticLockException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

@Import({TestcontainersConfiguration.class, ExpenseTestClockConfiguration.class})
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class EntryEditingApiTests {
    @Value("${local.server.port}") int port;
    @Autowired JsonMapper mapper;
    @Autowired JdbcTemplate jdbc;
    @Autowired ExpenseService expenses;
    @Autowired IncomeService incomes;
    @Autowired EntityManager entityManager;
    @Autowired PlatformTransactionManager transactionManager;
    final HttpClient client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();

    @BeforeEach
    void clearIsolatedDatabase() {
        jdbc.update("DELETE FROM expenses");
        jdbc.update("DELETE FROM incomes");
    }

    @ParameterizedTest @ValueSource(strings = {"expenses", "incomes"})
    void updatesAllFieldsPreservingIdentityCountAndOldRepresentations(String type) throws Exception {
        String path = create(type);
        var current = send("GET", path, null, Map.of());
        String tag = tag(current);
        assertThat(current.statusCode()).isEqualTo(200);
        assertThat(mapper.readTree(current.body()).size()).isEqualTo(6);
        var input = input(type);
        input.put("description", "\u2000Editada 😀\u0085");
        input.put("category", "OUTROS");
        input.put("amount", "0.20");
        input.put(dateField(type), "2026-11-30");
        var updated = send("PUT", path, mapper.writeValueAsString(input), Map.of("If-Match", tag));
        assertThat(updated.statusCode()).isEqualTo(200);
        assertThat(updated.headers().firstValue("ETag")).isEmpty();
        assertThat(updated.headers().firstValue("Last-Modified")).isEmpty();
        assertThat(updated.headers().firstValue("Cache-Control")).contains("no-store");
        var body = mapper.readTree(updated.body());
        assertThat(body.size()).isEqualTo(6);
        assertThat(body.get("id")).isEqualTo(mapper.readTree(current.body()).get("id"));
        assertThat(body.get("description").stringValue()).isEqualTo("Editada 😀");
        assertThat(body.get(dateField(type)).stringValue()).isEqualTo("2026-11-30");
        assertThat(body.get("amount").stringValue()).isEqualTo("0.20");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM " + type, Long.class)).isEqualTo(1);
        var readBack = send("GET", path, null, Map.of());
        assertThat(mapper.readTree(readBack.body())).isEqualTo(body);
        assertThat(tag(readBack)).isNotEqualTo(tag);
        var list = json(send("GET", "/api/v1/" + type, null, Map.of()));
        assertThat(list.get("items").get(0)).isEqualTo(body);
        assertThat(json(send("GET", "/api/v1/" + type + "?startDate=2026-12-01&endDate=2026-12-31", null, Map.of()))
                .get("items").size()).isZero();
        assertThat(json(send("GET", "/api/v1/" + type + "?startDate=2026-11-30&endDate=2026-11-30", null, Map.of()))
                .get("items").size()).isEqualTo(1);
    }

    @ParameterizedTest @ValueSource(strings = {"expenses", "incomes"})
    void changesEachEditableFieldIndividually(String type) throws Exception {
        String path = create(type);
        var input = input(type);
        for (var change : Map.of("description", "Outra", "category", "OUTROS", "amount", "85.50", dateField(type), "2026-12-18").entrySet()) {
            var current = send("GET", path, null, Map.of());
            input.put(change.getKey(), change.getValue());
            var response = send("PUT", path, mapper.writeValueAsString(input), Map.of("If-Match", tag(current)));
            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(json(response).get(change.getKey()).stringValue()).isEqualTo(change.getValue());
        }
    }

    @ParameterizedTest @ValueSource(strings = {"expenses", "incomes"})
    void rejectsInvalidDomainWithoutChangingFieldsOrVersion(String type) throws Exception {
        String path = create(type);
        var before = send("GET", path, null, Map.of());
        var invalid = List.of(Map.entry("description", "\u0000"), Map.entry("description", " "),
                Map.entry("description", "😀".repeat(121)), Map.entry("category", type.equals("expenses") ? "SALARIO" : "ALIMENTACAO"),
                Map.entry("amount", "0"), Map.entry("amount", "1.230"), Map.entry("amount", "1000000000.00"),
                Map.entry("amount", "-1"), Map.entry("amount", "01"), Map.entry("amount", "1e2"),
                Map.entry(dateField(type), "2026-12-20"), Map.entry(dateField(type), "2026-02-30"),
                Map.entry(dateField(type), "0000-01-01"));
        for (var value : invalid) {
            var input = input(type); input.put(value.getKey(), value.getValue());
            var response = send("PUT", path, mapper.writeValueAsString(input), Map.of("If-Match", tag(before)));
            problem(response, 422, "VALIDATION_ERROR", path);
            assertThat(json(response).get("errors").get(0).get("field").stringValue()).isEqualTo(value.getKey());
            var after = send("GET", path, null, Map.of());
            assertThat(after.body()).isEqualTo(before.body());
            assertThat(tag(after)).isEqualTo(tag(before));
        }
    }

    @ParameterizedTest @ValueSource(strings = {"expenses", "incomes"})
    void acceptsExistingDomainBoundariesAndExactMoney(String type) throws Exception {
        String path = create(type);
        for (String amount : List.of("0.01", "0.10", "0.20", "999999999.99")) {
            var input = input(type); input.put("amount", amount);
            input.put("description", "\u2000" + "😀".repeat(120) + "\u0085");
            input.put(dateField(type), "0001-01-01");
            var response = send("PUT", path, mapper.writeValueAsString(input), Map.of("If-Match", tag(send("GET", path, null, Map.of()))));
            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(json(response).get("amount").stringValue()).isEqualTo(amount);
            assertThat(json(response).get("description").stringValue().codePointCount(0, 240)).isEqualTo(120);
        }
    }

    @ParameterizedTest @ValueSource(strings = {"expenses", "incomes"})
    void enforcesVersionProfileAndPrecedence(String type) throws Exception {
        String path = create(type); String body = mapper.writeValueAsString(input(type));
        problem(send("PUT", path, body, Map.of()), 428, "VERSION_REQUIRED", path);
        for (String tag : List.of("", "*", "W/\"old\"", "old", "\"a\", \"b\"")) {
            problem(send("PUT", path, body, Map.of("If-Match", tag)), 400, "INVALID_REQUEST", path);
        }
        problem(send("PUT", path, body, Map.of("If-Match", "\"unknown\"")), 412, "VERSION_CONFLICT", path);
        String tag = tag(send("GET", path, null, Map.of()));
        assertThat(send("PUT", path, body, Map.of("If-Match", " \t" + tag + " \t")).statusCode()).isEqualTo(200);
        problem(send("PUT", path, body, Map.of("If-Match", tag)), 412, "VERSION_CONFLICT", path);
        var bad = input(type); bad.put("amount", "0");
        problem(send("PUT", path, mapper.writeValueAsString(bad), Map.of()), 422, "VALIDATION_ERROR", path);
        assertThat(jdbc.queryForObject("SELECT version FROM " + type, Long.class)).isEqualTo(1);
    }

    @ParameterizedTest @ValueSource(strings = {"expenses", "incomes"})
    void rejectsImmutableExtraMissingAndNonStringProperties(String type) throws Exception {
        String path = create(type); var before = send("GET", path, null, Map.of());
        for (String key : List.of("id", "type", "version", "currency", type.equals("expenses") ? "receivedDate" : "expenseDate")) {
            var input = input(type); input.put(key, "extra");
            problem(send("PUT", path, mapper.writeValueAsString(input), Map.of("If-Match", tag(before))), 400, "INVALID_REQUEST", path);
        }
        for (String body : List.of("{}", "[]", "null", "{", "", "{\"amount\":1}")) {
            problem(send("PUT", path, body, Map.of("If-Match", tag(before))), 400, "INVALID_REQUEST", path);
        }
        assertThat(send("GET", path, null, Map.of()).body()).isEqualTo(before.body());
        assertThat(tag(send("GET", path, null, Map.of()))).isEqualTo(tag(before));
    }

    @ParameterizedTest @ValueSource(strings = {"expenses", "incomes"})
    void neverUpsertsAndValidatesIdsAndQueryBeforeStorage(String type) throws Exception {
        String path = "/api/v1/" + type + "/" + UUID.randomUUID();
        String body = mapper.writeValueAsString(input(type));
        problem(send("GET", path, null, Map.of()), 404, "RECORD_NOT_FOUND", path);
        problem(send("PUT", path, body, Map.of("If-Match", "\"unknown\"")), 404, "RECORD_NOT_FOUND", path);
        for (String id : List.of("invalid", "1-1-1-1-1", "AAAAAAAA-AAAA-AAAA-AAAA-AAAAAAAAAAAA")) {
            String bad = "/api/v1/" + type + "/" + id;
            problem(send("GET", bad, null, Map.of()), 400, "INVALID_REQUEST", bad);
        }
        String other = create(type.equals("expenses") ? "incomes" : "expenses");
        String wrongType = "/api/v1/" + type + other.substring(other.lastIndexOf('/'));
        problem(send("GET", wrongType, null, Map.of()), 404, "RECORD_NOT_FOUND", wrongType);
        problem(send("GET", path + "?unknown=1", null, Map.of()), 400, "INVALID_REQUEST", path);
        problem(send("GET", path, "{}", Map.of()), 400, "INVALID_REQUEST", path);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM " + type, Long.class)).isZero();
    }

    @ParameterizedTest @ValueSource(strings = {"expenses", "incomes"})
    void checksMediaNegotiationDuplicateHeadersAndCors(String type) throws Exception {
        String path = create(type); String body = mapper.writeValueAsString(input(type));
        String tag = tag(send("GET", path, null, Map.of()));
        problem(send("PUT", path, body, Map.of("If-Match", tag, "Accept", "text/plain")), 406, "NOT_ACCEPTABLE", path);
        problem(send("PUT", path, body, Map.of("If-Match", tag, "Content-Type", "text/plain")), 415, "UNSUPPORTED_MEDIA_TYPE", path);
        var duplicate = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json").header("If-Match", tag).header("If-Match", tag)
                .PUT(HttpRequest.BodyPublishers.ofString(body)).build();
        problem(client.send(duplicate, HttpResponse.BodyHandlers.ofString()), 400, "INVALID_REQUEST", path);
        var preflight = send("OPTIONS", path, null, Map.of("Origin", "http://localhost:3000",
                "Access-Control-Request-Method", "PUT", "Access-Control-Request-Headers", "content-type,if-match"));
        assertThat(preflight.statusCode()).isEqualTo(200);
        assertThat(preflight.headers().firstValue("Access-Control-Allow-Origin")).contains("http://localhost:3000");
        assertThat(preflight.headers().firstValue("Access-Control-Allow-Methods").orElseThrow()).contains("PUT");
        assertThat(preflight.headers().firstValue("Access-Control-Allow-Credentials")).isEmpty();
        var get = send("GET", path, null, Map.of("Origin", "http://localhost:3000"));
        assertThat(get.headers().firstValue("Access-Control-Expose-Headers").orElseThrow()).contains("ETag");
        assertThat(send("OPTIONS", path, null, Map.of("Origin", "http://elsewhere:3000", "Access-Control-Request-Method", "PUT")).statusCode()).isEqualTo(403);
        assertThat(send("OPTIONS", "/api/v1/expenses/summary", null, Map.of("Origin", "http://localhost:3000", "Access-Control-Request-Method", "PUT")).statusCode()).isEqualTo(403);
        assertThat(tag(send("GET", path, null, Map.of()))).isEqualTo(tag);
    }

    @ParameterizedTest @ValueSource(strings = {"expenses", "incomes"})
    void staleTagCannotReviveAfterChangingAndRestoringData(String type) throws Exception {
        String path = create(type); String old = tag(send("GET", path, null, Map.of()));
        var changed = input(type); changed.put("amount", "0.20");
        assertThat(send("PUT", path, mapper.writeValueAsString(changed), Map.of("If-Match", old)).statusCode()).isEqualTo(200);
        assertThat(send("PUT", path, mapper.writeValueAsString(input(type)), Map.of("If-Match", tag(send("GET", path, null, Map.of())))).statusCode()).isEqualTo(200);
        problem(send("PUT", path, mapper.writeValueAsString(input(type)), Map.of("If-Match", old)), 412, "VERSION_CONFLICT", path);
    }

    @ParameterizedTest @ValueSource(strings = {"expenses", "incomes"})
    void coordinatesTwoTransactionsAfterReadingIncludingNoOp(String type) throws Exception {
        for (boolean noOp : List.of(false, true)) {
            String path = create(type); String originalTag = tag(send("GET", path, null, Map.of()));
            UUID id = UUID.fromString(path.substring(path.lastIndexOf('/') + 1));
            CountDownLatch read = new CountDownLatch(2);
            try (var pool = Executors.newFixedThreadPool(2)) {
                var futures = List.of(1, 2).stream().map(index -> pool.submit(() -> {
                    try {
                        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
                            if (type.equals("expenses")) entityManager.find(Expense.class, id);
                            else entityManager.find(Income.class, id);
                            read.countDown();
                            try { if (!read.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Read barrier timed out"); }
                            catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new IllegalStateException(e); }
                            String amount = noOp ? "0.10" : "0." + (index == 1 ? "20" : "30");
                            if (type.equals("expenses")) expenses.update(id, new CreateExpenseRequest("Fictícia", "ALIMENTACAO", amount, "2026-12-19"), originalTag);
                            else incomes.update(id, new CreateIncomeRequest("Fictícia", "SALARIO", amount, "2026-12-19"), originalTag);
                        });
                        return "committed";
                    } catch (RuntimeException e) {
                        for (Throwable cause=e; cause!=null; cause=cause.getCause()) {
                            if (cause instanceof OptimisticLockException || cause instanceof OptimisticLockingFailureException) return "conflict";
                        }
                        throw e;
                    }
                })).toList();
                assertThat(List.of(futures.get(0).get(20, TimeUnit.SECONDS), futures.get(1).get(20, TimeUnit.SECONDS)))
                        .containsExactlyInAnyOrder("committed", "conflict");
            }
            assertThat(jdbc.queryForObject("SELECT version FROM " + type + " WHERE id=?", Long.class, id)).isEqualTo(1);
            assertThat(jdbc.queryForObject("SELECT amount FROM " + type + " WHERE id=?", BigDecimal.class, id))
                    .isIn(new BigDecimal(noOp ? "0.10" : "0.20"), new BigDecimal(noOp ? "0.10" : "0.30"));
        }
    }

    @Test
    void reducingExpenseByNinetyUpdatesExactMonthlyTotalsAndRejectsStaleVersion() throws Exception {
        var income = input("incomes");
        income.put("description", "Manutenção 007 receita fictícia");
        income.put("amount", "200.00");
        var createdIncome = send("POST", "/api/v1/incomes", mapper.writeValueAsString(income), Map.of());
        assertThat(createdIncome.statusCode()).isEqualTo(201);
        var expense = input("expenses");
        expense.put("description", "Manutenção 007 despesa fictícia");
        expense.put("amount", "100.00");
        var createdExpense = send("POST", "/api/v1/expenses", mapper.writeValueAsString(expense), Map.of());
        assertThat(createdExpense.statusCode()).isEqualTo(201);
        String id = json(createdExpense).get("id").stringValue();
        String path = "/api/v1/expenses/" + id;
        String summaryPath = "/api/v1/financial-summary?year=2026&month=12";
        var before = json(send("GET", summaryPath, null, Map.of()));
        assertThat(before.get("incomeTotal").stringValue()).isEqualTo("200.00");
        assertThat(before.get("expenseTotal").stringValue()).isEqualTo("100.00");
        assertThat(before.get("balance").stringValue()).isEqualTo("100.00");
        var current = send("GET", path, null, Map.of());
        assertThat(current.statusCode()).isEqualTo(200);
        String originalTag = tag(current);
        expense.put("amount", "10.00");
        var updated = send("PUT", path, mapper.writeValueAsString(expense), Map.of("If-Match", originalTag));
        assertThat(updated.statusCode()).isEqualTo(200);
        assertThat(json(updated).get("id").stringValue()).isEqualTo(id);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM expenses", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM incomes", Long.class)).isEqualTo(1);
        var after = json(send("GET", summaryPath, null, Map.of()));
        assertThat(after.get("incomeTotal").stringValue()).isEqualTo("200.00");
        assertThat(after.get("expenseTotal").stringValue()).isEqualTo("10.00");
        assertThat(after.get("balance").stringValue()).isEqualTo("190.00");
        assertThat(new BigDecimal(after.get("balance").stringValue())
                .subtract(new BigDecimal(before.get("balance").stringValue())))
                .isEqualByComparingTo("90.00");
        // JDBC performs a new database read outside the JPA persistence context.
        assertThat(jdbc.queryForObject("SELECT amount FROM expenses WHERE id = ?", BigDecimal.class, UUID.fromString(id)))
                .isEqualByComparingTo("10.00");
        assertThat(jdbc.queryForObject("SELECT version FROM expenses WHERE id = ?", Long.class, UUID.fromString(id)))
                .isEqualTo(1);
        var readBack = send("GET", path, null, Map.of());
        assertThat(readBack.statusCode()).isEqualTo(200);
        assertThat(json(readBack)).isEqualTo(json(updated));
        assertThat(tag(readBack)).isNotEqualTo(originalTag);
        expense.put("amount", "1.00");
        problem(send("PUT", path, mapper.writeValueAsString(expense), Map.of("If-Match", originalTag)),
                412, "VERSION_CONFLICT", path);
        assertThat(json(send("GET", summaryPath, null, Map.of()))).isEqualTo(after);
        assertThat(json(send("GET", path, null, Map.of()))).isEqualTo(json(readBack));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM expenses", Long.class)).isEqualTo(1);
    }

    @Test
    void changingValueAndMonthProducesPositiveZeroAndNegativeMonthlyResults() throws Exception {
        String expense = create("expenses"), income = create("incomes");
        assertBalance("2026", "12", "0.00");
        var data = input("incomes"); data.put("amount", "0.30");
        assertThat(send("PUT", income, mapper.writeValueAsString(data), Map.of("If-Match", tag(send("GET", income, null, Map.of())))).statusCode()).isEqualTo(200);
        assertBalance("2026", "12", "0.20");
        data.put("receivedDate", "2026-11-30");
        assertThat(send("PUT", income, mapper.writeValueAsString(data), Map.of("If-Match", tag(send("GET", income, null, Map.of())))).statusCode()).isEqualTo(200);
        assertBalance("2026", "12", "-0.10"); assertBalance("2026", "11", "0.30");
        var expenseData = input("expenses"); expenseData.put("expenseDate", "2026-11-30");
        assertThat(send("PUT", expense, mapper.writeValueAsString(expenseData), Map.of("If-Match", tag(send("GET", expense, null, Map.of())))).statusCode()).isEqualTo(200);
        assertBalance("2026", "12", "0.00"); assertBalance("2026", "11", "0.20");
        assertThat(json(send("GET", "/api/v1/expenses/summary?year=2026&month=11", null, Map.of())).get("totalAmount").stringValue()).isEqualTo("0.10");
    }

    @ParameterizedTest @ValueSource(strings = {"expenses", "incomes"})
    void deferredCommitFailureRollsBackBothDataAndVersionWithSafeProblem(String type) throws Exception {
        String path = create(type);
        var before = send("GET", path, null, Map.of());
        for (String state : List.of("P0001", "08006")) {
            jdbc.execute("CREATE FUNCTION test_edit_failure() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN RAISE EXCEPTION 'private SQL password secret' USING ERRCODE = '"+state+"'; RETURN NEW; END; $$");
            jdbc.execute("CREATE CONSTRAINT TRIGGER test_edit_failure AFTER UPDATE ON "+type+" DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION test_edit_failure()");
            try {
                var data=input(type); data.put("amount","0.20");
                var response=send("PUT",path,mapper.writeValueAsString(data),Map.of("If-Match",tag(before)));
                problem(response,state.equals("08006")?503:500,state.equals("08006")?"SERVICE_UNAVAILABLE":"INTERNAL_ERROR",path);
                assertThat(response.body()).doesNotContain("private","SQL","password","secret","test_edit_failure");
                var after=send("GET",path,null,Map.of());
                assertThat(after.body()).isEqualTo(before.body());
                assertThat(tag(after)).isEqualTo(tag(before));
            } finally {
                jdbc.execute("DROP TRIGGER test_edit_failure ON "+type);
                jdbc.execute("DROP FUNCTION test_edit_failure()");
            }
        }
    }

    void assertBalance(String year, String month, String balance) throws Exception {
        assertThat(json(send("GET", "/api/v1/financial-summary?year="+year+"&month="+month, null, Map.of()))
                .get("balance").stringValue()).isEqualTo(balance);
    }
    String create(String type) throws Exception {
        var response = send("POST", "/api/v1/"+type, mapper.writeValueAsString(input(type)), Map.of());
        assertThat(response.statusCode()).isEqualTo(201);
        return "/api/v1/"+type+"/"+json(response).get("id").stringValue();
    }
    LinkedHashMap<String,String> input(String type) {
        var result = new LinkedHashMap<String,String>();
        result.put("description","Fictícia"); result.put("category",type.equals("expenses")?"ALIMENTACAO":"SALARIO");
        result.put("amount","0.10"); result.put(dateField(type),"2026-12-19"); return result;
    }
    String dateField(String type) {return type.equals("expenses")?"expenseDate":"receivedDate";}
    JsonNode json(HttpResponse<String> response) {return mapper.readTree(response.body());}
    String tag(HttpResponse<String> response) {return response.headers().firstValue("ETag").orElseThrow();}
    void problem(HttpResponse<String> response,int status,String code,String path) {
        assertThat(response.statusCode()).as(response.body()).isEqualTo(status);
        assertThat(response.headers().firstValue("Content-Type").orElseThrow()).startsWith("application/problem+json");
        assertThat(response.headers().firstValue("Cache-Control")).contains("no-store");
        var problem=json(response); assertThat(problem.size()).isEqualTo(7);
        assertThat(problem.get("code").stringValue()).isEqualTo(code);
        assertThat(problem.get("instance").stringValue()).isEqualTo(path);
        if(status!=422)assertThat(problem.get("errors").size()).isZero();
    }
    HttpResponse<String> send(String method,String path,String body,Map<String,String> headers) throws Exception {
        var request=HttpRequest.newBuilder(URI.create("http://localhost:"+port+path)).timeout(Duration.ofSeconds(20));
        if(body!=null && !headers.containsKey("Content-Type"))request.header("Content-Type","application/json; charset=utf-8");
        headers.forEach(request::header);
        return client.send(request.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
    }
}
