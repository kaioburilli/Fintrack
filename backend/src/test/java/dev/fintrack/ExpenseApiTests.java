package dev.fintrack;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

@Import({TestcontainersConfiguration.class, ExpenseTestClockConfiguration.class})
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ExpenseApiTests {
    private static final String PATH = "/api/v1/expenses";
    private static final String SUMMARY_PATH = PATH + "/summary";
    private final HttpClient client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private JsonMapper mapper;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void clearOnlyTheIsolatedTestDatabase() {
        jdbc.update("DELETE FROM expenses");
    }

    @AfterEach
    void removeTestCommitFailureTrigger() {
        jdbc.execute("DROP TRIGGER IF EXISTS test_fail_expense_commit ON expenses");
        jdbc.execute("DROP FUNCTION IF EXISTS test_fail_expense_commit()");
    }

    @Test
    void createsAndListsACommittedExpenseWithTheExactResponseContract() throws Exception {
        var response = post(request("  Almoço\u00A0", "ALIMENTACAO", "85.50", "2026-12-18"));
        assertThat(response.statusCode()).isEqualTo(201);
        assertJsonHeaders(response, "application/json");
        assertThat(response.headers().firstValue("Location")).isEmpty();
        JsonNode created = mapper.readTree(response.body());
        assertExpenseShape(created);
        assertThat(created.get("description").stringValue()).isEqualTo("Almoço");
        assertThat(created.get("category").stringValue()).isEqualTo("ALIMENTACAO");
        assertThat(created.get("amount").stringValue()).isEqualTo("85.50");
        assertThat(created.get("expenseDate").stringValue()).isEqualTo("2026-12-18");
        UUID id = UUID.fromString(created.get("id").stringValue());
        assertThat(jdbc.queryForObject("SELECT amount FROM expenses WHERE id = ?", BigDecimal.class, id))
                .isEqualTo(new BigDecimal("85.50"));
        assertThat(jdbc.queryForObject("SELECT expense_date FROM expenses WHERE id = ?", LocalDate.class, id))
                .isEqualTo(LocalDate.of(2026, 12, 18));
        var listing = send("GET", PATH, null, Map.of());
        assertThat(listing.statusCode()).isEqualTo(200);
        assertJsonHeaders(listing, "application/json");
        assertThat(mapper.readTree(listing.body()).get("items").get(0)).isEqualTo(created);
    }

    @Test
    void returnsAnEmptyEnvelopeWithoutTreatingItAsAnError() throws Exception {
        var response = send("GET", PATH, null, Map.of());
        assertThat(response.statusCode()).isEqualTo(200);
        assertJsonHeaders(response, "application/json");
        JsonNode body = mapper.readTree(response.body());
        assertThat(body.propertyNames()).containsExactly("items");
        assertThat(body.get("items").isArray()).isTrue();
        assertThat(body.get("items").size()).isZero();
    }

    @Test
    void preservesCentavosMinimumMaximumAndCanonicalDecimalStrings() throws Exception {
        Map<String, String> cases = Map.of("0.01", "0.01", "0.1", "0.10", "0.20", "0.20",
                "1", "1.00", "35.9", "35.90", "999999999.99", "999999999.99");
        for (var entry : cases.entrySet()) {
            var response = post(request("Valor fictício", "OUTROS", entry.getKey(), "2026-12-19"));
            assertThat(response.statusCode()).isEqualTo(201);
            JsonNode body = mapper.readTree(response.body());
            assertExpenseShape(body);
            assertThat(body.get("amount").stringValue()).isEqualTo(entry.getValue());
            assertThat(jdbc.queryForObject("SELECT amount FROM expenses WHERE id = ?", BigDecimal.class,
                    UUID.fromString(body.get("id").stringValue()))).isEqualTo(new BigDecimal(entry.getValue()));
        }
        JsonNode items = mapper.readTree(send("GET", PATH, null, Map.of()).body()).get("items");
        assertThat(items.valueStream().map(item -> item.get("amount").stringValue()).toList())
                .containsExactlyInAnyOrderElementsOf(cases.values());
    }

    @Test
    void acceptsAllCategoriesUnicodeDescriptionLimitAndAncientCivilDate() throws Exception {
        for (String category : List.of("ALIMENTACAO", "TRANSPORTE", "MORADIA", "SAUDE", "EDUCACAO", "LAZER", "OUTROS")) {
            var response = post(request("\u2000" + "😀".repeat(120) + "\u0085", category, "1", "0001-01-01"));
            assertThat(response.statusCode()).isEqualTo(201);
            JsonNode body = mapper.readTree(response.body());
            assertThat(body.get("description").stringValue()).isEqualTo("😀".repeat(120));
            assertThat(body.get("category").stringValue()).isEqualTo(category);
            assertThat(body.get("expenseDate").stringValue()).isEqualTo("0001-01-01");
            assertThat(jdbc.queryForObject("SELECT expense_date FROM expenses WHERE id = ?", LocalDate.class,
                    UUID.fromString(body.get("id").stringValue()))).isEqualTo(LocalDate.of(1, 1, 1));
        }
    }

    @Test
    void permitsDeliberateDuplicateExpensesWithDistinctIds() throws Exception {
        var request = request("Despesa repetida", "OUTROS", "35.90", "2026-12-19");
        var first = post(request);
        var second = post(request);
        assertThat(first.statusCode()).isEqualTo(201);
        assertThat(second.statusCode()).isEqualTo(201);
        assertThat(mapper.readTree(first.body()).get("id")).isNotEqualTo(mapper.readTree(second.body()).get("id"));
        assertThat(countExpenses()).isEqualTo(2);
    }

    @ParameterizedTest
    @MethodSource("invalidStructures")
    void rejectsInvalidJsonStructureWithoutCoercionOrPersistence(Object body) throws Exception {
        assertProblem(post(body), 400, "INVALID_REQUEST", "invalid-request");
        assertThat(countExpenses()).isZero();
    }

    static Stream<Object> invalidStructures() {
        List<Object> cases = new ArrayList<>();
        cases.add(null);
        cases.add(List.of());
        cases.add("text");
        cases.add(35);
        for (String field : List.of("description", "category", "amount", "expenseDate")) {
            var missing = validRequest();
            missing.remove(field);
            cases.add(missing);
            for (Object value : new Object[] {null, 35.90, true, List.of("1"), Map.of("value", "1")}) {
                var wrongType = validRequest();
                wrongType.put(field, value);
                cases.add(wrongType);
            }
        }
        for (String extra : List.of("id", "currency", "unknown")) {
            var request = validRequest();
            request.put(extra, "unaccepted");
            cases.add(request);
        }
        return cases.stream();
    }

    @Test
    void rejectsMissingMalformedDuplicateAndTrailingJson() throws Exception {
        String valid = mapper.writeValueAsString(validRequest());
        for (String body : List.of("", "{", valid + " {}", valid.replace("\"amount\":\"35.90\"",
                "\"amount\":\"35.90\",\"amount\":\"1\""))) {
            assertProblem(send("POST", PATH, body, Map.of("Content-Type", "application/json")),
                    400, "INVALID_REQUEST", "invalid-request");
        }
        assertThat(countExpenses()).isZero();
    }

    @ParameterizedTest
    @MethodSource("invalidDomainValues")
    void rejectsDomainViolationsWithFieldErrorsAndNoRecord(String field, String value, String code) throws Exception {
        var request = validRequest();
        request.put(field, value);
        var response = post(request);
        JsonNode body = assertProblem(response, 422, "VALIDATION_ERROR", "validation-error");
        assertThat(body.get("errors").size()).isEqualTo(1);
        JsonNode error = body.get("errors").get(0);
        assertThat(error.propertyNames()).containsExactlyInAnyOrder("field", "code", "message");
        assertThat(error.get("field").stringValue()).isEqualTo(field);
        assertThat(error.get("code").stringValue()).isEqualTo(code);
        assertThat(error.get("message").stringValue()).isNotBlank();
        assertThat(countExpenses()).isZero();
    }

    static Stream<Arguments> invalidDomainValues() {
        return Stream.of(
                Arguments.of("description", " \u00A0", "DESCRIPTION_REQUIRED"),
                Arguments.of("description", "😀".repeat(121), "DESCRIPTION_TOO_LONG"),
                Arguments.of("description", "a\0b", "DESCRIPTION_INVALID_CHARACTERS"),
                Arguments.of("category", "outros", "INVALID_CATEGORY"),
                Arguments.of("category", "OUTROS ", "INVALID_CATEGORY"),
                Arguments.of("amount", "0.00", "AMOUNT_OUT_OF_RANGE"),
                Arguments.of("amount", "1000000000.00", "AMOUNT_OUT_OF_RANGE"),
                Arguments.of("amount", "-1", "INVALID_AMOUNT_FORMAT"),
                Arguments.of("amount", "1.001", "INVALID_AMOUNT_FORMAT"),
                Arguments.of("amount", "1.230", "INVALID_AMOUNT_FORMAT"),
                Arguments.of("amount", "01.00", "INVALID_AMOUNT_FORMAT"),
                Arguments.of("amount", "1e2", "INVALID_AMOUNT_FORMAT"),
                Arguments.of("amount", "35,90", "INVALID_AMOUNT_FORMAT"),
                Arguments.of("amount", "35.90\n", "INVALID_AMOUNT_FORMAT"),
                Arguments.of("expenseDate", "2026-02-29", "INVALID_DATE"),
                Arguments.of("expenseDate", "0000-01-01", "INVALID_DATE"),
                Arguments.of("expenseDate", "2026-12-19T00:00:00Z", "INVALID_DATE"),
                Arguments.of("expenseDate", "2026-12-20", "FUTURE_DATE"));
    }

    @Test
    void checksStructureBeforeDomainAndReturnsAllIndependentDomainErrors() throws Exception {
        var request = request(" ", "INVALID", "1.230", "2026-12-20");
        request.put("extra", "value");
        assertProblem(post(request), 400, "INVALID_REQUEST", "invalid-request");
        request.remove("extra");
        JsonNode problem = assertProblem(post(request), 422, "VALIDATION_ERROR", "validation-error");
        assertThat(problem.get("errors").valueStream().map(error -> error.get("field").stringValue()).toList())
                .containsExactlyInAnyOrder("description", "category", "amount", "expenseDate");
        assertThat(countExpenses()).isZero();
    }

    @Test
    void enforcesMediaNegotiationBeforeSaving() throws Exception {
        String body = mapper.writeValueAsString(validRequest());
        for (Map<String, String> headers : List.of(Map.<String, String>of(),
                Map.of("Content-Type", "text/plain"), Map.of("Content-Type", "application/problem+json"))) {
            assertProblem(send("POST", PATH, body, headers), 415, "UNSUPPORTED_MEDIA_TYPE", "unsupported-media-type");
        }
        assertProblem(send("POST", PATH, body, Map.of("Content-Type", "application/json", "Accept", "text/html")),
                406, "NOT_ACCEPTABLE", "not-acceptable");
        assertProblem(send("GET", PATH, null, Map.of("Accept", "application/xml")),
                406, "NOT_ACCEPTABLE", "not-acceptable");
        assertThat(countExpenses()).isZero();
        assertThat(send("POST", PATH, body, Map.of("Content-Type", "application/json; charset=UTF-8",
                "Accept", "*/*")).statusCode()).isEqualTo(201);
    }

    @Test
    void rejectsQueryParametersAndGetBodies() throws Exception {
        for (String query : List.of("?page=0", "?size=10", "?sort=id", "?from=2026-01-01", "?unexpected")) {
            assertProblem(send("GET", PATH + query, null, Map.of()), 400, "INVALID_REQUEST", "invalid-request");
            assertProblem(send("POST", PATH + query, mapper.writeValueAsString(validRequest()),
                    Map.of("Content-Type", "application/json")), 400, "INVALID_REQUEST", "invalid-request");
        }
        assertProblem(send("GET", PATH, "{}", Map.of("Content-Type", "application/json")),
                400, "INVALID_REQUEST", "invalid-request");
        assertThat(countExpenses()).isZero();
    }

    @Test
    void ordersEveryRecordByExpenseDateThenUnsignedUuidWithoutPagination() throws Exception {
        record Seed(UUID id, LocalDate date) { }
        List<Seed> seeds = new ArrayList<>();
        for (int index = 0; index < 31; index++) {
            String prefix = index % 2 == 0 ? "80000000" : "10000000";
            UUID id = UUID.fromString(prefix + "-0000-4000-8000-" + String.format("%012d", index));
            LocalDate date = LocalDate.of(2026, 12, 19).minusDays(index % 3);
            seeds.add(new Seed(id, date));
            jdbc.update("INSERT INTO expenses (id, description, category, amount, expense_date) VALUES (?, ?, ?, ?, ?)",
                    id, "Despesa fictícia", "OUTROS", new BigDecimal("1.00"), date);
        }
        List<String> expected = seeds.stream().sorted(Comparator.comparing(Seed::date).reversed()
                .thenComparing(seed -> seed.id().toString())).map(seed -> seed.id().toString()).toList();
        for (int attempt = 0; attempt < 2; attempt++) {
            JsonNode items = mapper.readTree(send("GET", PATH, null, Map.of()).body()).get("items");
            assertThat(items.size()).isEqualTo(31);
            assertThat(items.valueStream().map(item -> item.get("id").stringValue()).toList()).containsExactlyElementsOf(expected);
        }
    }

    @Test
    void neverReturnsCreatedWhenTheDatabaseRejectsTheCommit() throws Exception {
        jdbc.execute("""
                CREATE FUNCTION test_fail_expense_commit() RETURNS trigger LANGUAGE plpgsql AS $$
                BEGIN
                    RAISE EXCEPTION 'test-only deferred failure with internal SQL details';
                    RETURN NEW;
                END;
                $$
                """);
        jdbc.execute("""
                CREATE CONSTRAINT TRIGGER test_fail_expense_commit AFTER INSERT ON expenses
                DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION test_fail_expense_commit()
                """);
        var response = post(validRequest());
        assertProblem(response, 500, "INTERNAL_ERROR", "internal-error");
        assertThat(response.body()).doesNotContain("deferred", "SQL", "EXCEPTION", "test_fail_expense_commit");
        assertThat(countExpenses()).isZero();
    }

    @Test
    void allowsOnlyTheLocalWebOriginAndDoesNotExposeOtherBusinessOperations() throws Exception {
        String filtered = PATH + "?startDate=2026-11-01&endDate=2026-11-30";
        var filteredPreflight = send("OPTIONS", filtered, null, Map.of("Origin", "http://localhost:3000",
                "Access-Control-Request-Method", "GET", "Access-Control-Request-Headers", "content-type"));
        assertThat(filteredPreflight.statusCode()).isEqualTo(200);
        assertThat(filteredPreflight.headers().firstValue("Access-Control-Allow-Origin")).contains("http://localhost:3000");
        assertThat(filteredPreflight.headers().firstValue("Access-Control-Allow-Credentials")).isEmpty();
        var filteredGet = send("GET", filtered, null, Map.of("Origin", "http://localhost:3000"));
        assertThat(filteredGet.statusCode()).isEqualTo(200);
        assertThat(filteredGet.headers().firstValue("Access-Control-Allow-Origin")).contains("http://localhost:3000");
        var preflight = send("OPTIONS", PATH, null, Map.of("Origin", "http://localhost:3000",
                "Access-Control-Request-Method", "POST", "Access-Control-Request-Headers", "content-type"));
        assertThat(preflight.statusCode()).isEqualTo(200);
        assertThat(preflight.headers().firstValue("Access-Control-Allow-Origin")).contains("http://localhost:3000");
        assertThat(preflight.headers().firstValue("Access-Control-Allow-Credentials")).isEmpty();
        var allowed = send("GET", PATH, null, Map.of("Origin", "http://localhost:3000"));
        assertThat(allowed.statusCode()).isEqualTo(200);
        assertThat(allowed.headers().firstValue("Access-Control-Allow-Origin")).contains("http://localhost:3000");
        var denied = send("OPTIONS", PATH, null, Map.of("Origin", "http://example.invalid",
                "Access-Control-Request-Method", "POST"));
        assertThat(denied.headers().firstValue("Access-Control-Allow-Origin")).isEmpty();
        assertThat(send("DELETE", PATH, null, Map.of()).statusCode()).isEqualTo(405);
        assertThat(send("PUT", PATH, "{}", Map.of("Content-Type", "application/json")).statusCode()).isEqualTo(405);
        assertThat(send("GET", PATH + "/00000000-0000-4000-8000-000000000001", null, Map.of()).statusCode()).isEqualTo(404);
    }

    private long countExpenses() {
        return jdbc.queryForObject("SELECT count(*) FROM expenses", Long.class);
    }

    // AC-FP-01/02/03/06/08/14: real PostgreSQL selection, unsigned UUID order and unchanged DTOs.
    @Test
    void filtersInclusiveBoundariesSameDayAndEmptyPeriodsWithoutChangingTheCollection() throws Exception {
        for (String date : List.of("2026-10-31", "2026-11-01", "2026-11-15", "2026-11-30", "2026-12-01",
                "2024-02-29", "0001-01-01")) {
            assertThat(post(request("Fictícia " + date, "OUTROS", "1.00", date)).statusCode()).isEqualTo(201);
        }
        long count = countExpenses();
        var response = send("GET", PATH + "?endDate=2026-11-30&startDate=2026-11-01", null, Map.of());
        assertThat(response.statusCode()).isEqualTo(200);
        assertJsonHeaders(response, "application/json");
        var body = mapper.readTree(response.body());
        assertThat(body.propertyNames()).containsExactly("items");
        var items = body.get("items");
        assertThat(items.valueStream().map(item -> item.get("expenseDate").stringValue()).toList())
                .containsExactly("2026-11-30", "2026-11-15", "2026-11-01");
        items.valueStream().forEach(this::assertExpenseShape);
        for (String date : List.of("0001-01-01", "2024-02-29", "2026-11-15", "2099-01-01", "9999-12-31")) {
            var day = send("GET", PATH + "?startDate=" + date + "&endDate=" + date, null, Map.of());
            assertThat(day.statusCode()).isEqualTo(200);
            assertJsonHeaders(day, "application/json");
            assertThat(mapper.readTree(day.body()).get("items").size()).isEqualTo(date.compareTo("2026-12-21") > 0 ? 0 : 1);
        }
        assertThat(mapper.readTree(send("GET", PATH + "?startDate=0001-01-01&endDate=9999-12-31", null, Map.of())
                .body()).get("items").size()).isEqualTo((int) count);
        assertThat(mapper.readTree(send("GET", PATH, null, Map.of()).body()).get("items").size()).isEqualTo((int) count);
        assertThat(countExpenses()).isEqualTo(count);
    }

    @Test
    void filtersMoreThan31MatchingRowsAndOrdersSameDayUuidsByUnsignedBytes() throws Exception {
        List<String> ids = new ArrayList<>();
        for (int index = 0; index < 40; index++) {
            String id = (index % 2 == 0 ? "80000000" : "10000000") + "-0000-4000-8000-" + String.format("%012d", index);
            ids.add(id);
            jdbc.update("INSERT INTO expenses (id, description, category, amount, expense_date) VALUES (?, ?, ?, ?, ?)",
                    UUID.fromString(id), "Fictícia", "OUTROS", new BigDecimal("1.00"), LocalDate.of(2026, 11, 15));
        }
        post(request("Fora", "OUTROS", "1", "2026-11-14"));
        post(request("Fora", "OUTROS", "1", "2026-11-16"));
        for (int attempt = 0; attempt < 2; attempt++) {
            var response = send("GET", PATH + "?startDate=2026-11-15&endDate=2026-11-15", null, Map.of());
            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(mapper.readTree(response.body()).get("items").valueStream()
                    .map(item -> item.get("id").stringValue()).toList()).containsExactlyElementsOf(ids.stream().sorted().toList());
        }
    }

    // AC-FP-05/06/07/14: all malformed filters retain the existing 400 contract.
    @Test
    void rejectsMalformedFiltersBodiesAndPostQueriesAndPreservesNegotiation() throws Exception {
        for (String query : List.of("startDate=2026-11-01", "endDate=2026-11-30", "startDate=&endDate=",
                "startDate&endDate=2026-11-30", "startDate=2026-11-01&endDate",
                "startDate=2026-11-01&startDate=2026-11-01&endDate=2026-11-30",
                "startDate=2026-11-01&endDate=2026-11-30&endDate=2026-12-01",
                "startDate=2026-11-01&endDate=2026-11-30&page=0",
                "startDate=2026-12-01&endDate=2026-11-01")) {
            assertProblem(send("GET", PATH + "?" + query, null, Map.of()), 400, "INVALID_REQUEST", "invalid-request");
        }
        for (String date : List.of("", "2026-02-29", "2026-04-31", "0000-01-01", "10000-01-01", "01/11/2026",
                "2026-1-01", "2026-01-1", "text", "%202026-11-01", "2026-11-01%20", "2026-11-01%0A",
                "2026-11-01T00:00:00Z", "2026-11-01%2B03:00")) {
            for (String query : List.of("startDate=" + date + "&endDate=9999-12-31", "startDate=0001-01-01&endDate=" + date)) {
                assertProblem(send("GET", PATH + "?" + query, null, Map.of()), 400, "INVALID_REQUEST", "invalid-request");
            }
        }
        String filtered = PATH + "?startDate=2026-11-01&endDate=2026-11-30";
        assertProblem(send("GET", filtered, "{}", Map.of("Content-Type", "application/json")), 400, "INVALID_REQUEST", "invalid-request");
        assertProblem(send("POST", filtered, mapper.writeValueAsString(validRequest()), Map.of("Content-Type", "application/json")),
                400, "INVALID_REQUEST", "invalid-request");
        assertProblem(send("GET", filtered, null, Map.of("Accept", "text/html")), 406, "NOT_ACCEPTABLE", "not-acceptable");
        assertThat(countExpenses()).isZero();
    }

    @Test
    void summarizesTheWholeMonthWithBothBoundariesAndExcludesAdjacentMonthsAndYears() throws Exception {
        seedExpense("2026-10-31", "10.00");
        seedExpense("2026-11-01", "85.50");
        seedExpense("2026-11-30", "14.50");
        seedExpense("2026-12-01", "20.00");
        seedExpense("2025-11-01", "5.00");
        assertSummary("year=2026&month=11", 2026, 11, "100.00");
        assertSummary("month=12&year=2026", 2026, 12, "20.00");
        assertSummary("year=2025&month=11", 2025, 11, "5.00");

        // A filtered collection neither changes the monthly total nor loses its own contract.
        var filtered = send("GET", PATH + "?startDate=2026-11-30&endDate=2026-11-30", null, Map.of());
        assertThat(filtered.statusCode()).isEqualTo(200);
        assertThat(mapper.readTree(filtered.body()).get("items").size()).isEqualTo(1);
        assertSummary("year=2026&month=11", 2026, 11, "100.00");
        assertThat(mapper.readTree(send("GET", PATH, null, Map.of()).body()).get("items").size()).isEqualTo(5);
        assertThat(countExpenses()).isEqualTo(5);
    }

    @Test
    void includesFebruaryCommonAndLeapYearBoundaries() throws Exception {
        for (String date : List.of("2024-01-31", "2024-02-01", "2024-02-28", "2024-02-29", "2024-03-01",
                "2026-01-31", "2026-02-01", "2026-02-28", "2026-03-01")) {
            seedExpense(date, "1.00");
        }
        assertSummary("year=2024&month=2", 2024, 2, "3.00");
        assertSummary("year=2026&month=2", 2026, 2, "2.00");
    }

    @Test
    void separatesDecemberAndJanuaryAndIncludesAllDaysEvenBeyondTheServerClock() throws Exception {
        // Fixtures in the isolated PostgreSQL exercise query bounds independently of POST's future-date rule.
        seedExpense("2026-12-01", "1.00");
        seedExpense("2026-12-31", "2.00");
        seedExpense("2027-01-01", "4.00");
        seedExpense("2027-01-31", "8.00");
        seedExpense("2027-02-01", "16.00");
        assertSummary("year=2026&month=12", 2026, 12, "3.00");
        assertSummary("year=2027&month=1", 2027, 1, "12.00");
        assertProblem(post(request("Futura", "OUTROS", "1.00", "2026-12-31")),
                422, "VALIDATION_ERROR", "validation-error");
        assertThat(countExpenses()).isEqualTo(5);
    }

    @Test
    void summarizesExtremeYearsWithFourDigitQueryAndNumericResponse() throws Exception {
        seedExpense("0001-01-01", "1.00");
        seedExpense("0001-01-31", "2.00");
        seedExpense("0001-02-01", "4.00");
        seedExpense("9999-11-30", "8.00");
        seedExpense("9999-12-01", "16.00");
        seedExpense("9999-12-31", "32.00");
        assertSummary("year=0001&month=1", 1, 1, "3.00");
        assertSummary("year=9999&month=12", 9999, 12, "48.00");
        assertSummary("year=0999&month=9", 999, 9, "0.00");
    }

    @Test
    void returnsZeroForEmptyDatabaseAndEmptyMonthsIncludingFutureMonths() throws Exception {
        assertSummary("year=2026&month=12", 2026, 12, "0.00");
        seedExpense("2026-12-01", "1.00");
        assertSummary("year=2026&month=11", 2026, 11, "0.00");
        assertSummary("year=2099&month=1", 2099, 1, "0.00");
    }

    @Test
    void calculatesExactCentavosFromConfirmedCreatesAndIncludesEveryDuplicate() throws Exception {
        assertThat(post(request("Fictícia", "OUTROS", "0.10", "2026-12-19")).statusCode()).isEqualTo(201);
        assertSummary("year=2026&month=12", 2026, 12, "0.10");
        assertThat(post(request("Fictícia", "OUTROS", "0.20", "2026-12-19")).statusCode()).isEqualTo(201);
        assertSummary("year=2026&month=12", 2026, 12, "0.30");
        for (int index = 0; index < 40; index++) seedExpense("2026-12-19", "0.01");
        assertSummary("year=2026&month=12", 2026, 12, "0.70");
        assertThat(countExpenses()).isEqualTo(42);
    }

    @Test
    void permitsTotalsAboveTheIndividualExpenseLimit() throws Exception {
        for (int index = 0; index < 2; index++) {
            assertThat(post(request("Máxima", "OUTROS", "999999999.99", "2026-11-30")).statusCode()).isEqualTo(201);
        }
        assertSummary("year=2026&month=11", 2026, 11, "1999999999.98");
        assertThat(countExpenses()).isEqualTo(2);
    }

    @Test
    void rejectsMalformedSummaryQueryAndBodyAndPreservesCollectionQueryRules() throws Exception {
        for (String query : List.of("", "?", "?year=2026", "?month=12", "?year=&month=12", "?year=2026&month=",
                "?year&month=12", "?year=2026&month", "?year=2026&year=2026&month=12",
                "?year=2026&year=2025&month=12", "?year=2026&month=12&month=12", "?year=2026&month=12&month=1",
                "?Year=2026&month=12", "?year=2026&Month=12", "?year=2026&month=12&startDate=2026-12-01",
                "?year=2026&month=12&endDate=2026-12-31", "?year=2026&month=12&page=0",
                "?year=2026&month=12&size=1", "?year=2026&month=12&sort=id",
                "?startDate=2026-12-01&endDate=2026-12-31", "?year%5B%5D=2026&month=12")) {
            assertSummaryBadRequest(SUMMARY_PATH + query, null);
        }
        assertSummaryBadRequest(SUMMARY_PATH + "?year=2026&month=12", "{}");
        assertSummaryBadRequest(SUMMARY_PATH + "?year=2026&month=12", " ");
        assertProblem(send("GET", PATH + "?year=2026&month=12", null, Map.of()),
                400, "INVALID_REQUEST", "invalid-request");
        assertProblem(send("POST", PATH + "?year=2026&month=12", mapper.writeValueAsString(validRequest()),
                Map.of("Content-Type", "application/json")), 400, "INVALID_REQUEST", "invalid-request");
        assertThat(countExpenses()).isZero();
    }

    @Test
    void rejectsNoncanonicalSummaryYearAndMonthAfterUrlDecoding() throws Exception {
        for (String year : List.of("0000", "1", "26", "02026", "10000", "%2B001", "-001", "%202026", "2026%20",
                "2026%0A", "%EF%BC%92%EF%BC%90%EF%BC%92%EF%BC%96", "2026.0", "2026,1", "2e03", "text", "2026-12-01")) {
            assertSummaryBadRequest(SUMMARY_PATH + "?year=" + year + "&month=12", null);
        }
        for (String month : List.of("0", "00", "01", "09", "13", "001", "%2B1", "-1", "%201", "1%20", "1%0A",
                "%EF%BC%91", "1.0", "1,2", "1e1", "text", "2026-12-01")) {
            assertSummaryBadRequest(SUMMARY_PATH + "?year=2026&month=" + month, null);
        }
        assertSummary("%79ear=%32%30%32%36&month=%31%32", 2026, 12, "0.00");
        for (int month = 1; month <= 12; month++) {
            assertSummary("year=2026&month=" + month, 2026, month, "0.00");
        }
    }

    @Test
    void negotiatesSummaryRepresentationAndAllowsOnlyTheLocalGetPreflight() throws Exception {
        String path = SUMMARY_PATH + "?year=2026&month=12";
        assertProblem(send("GET", path, null, Map.of("Accept", "text/html")),
                406, "NOT_ACCEPTABLE", "not-acceptable", SUMMARY_PATH);
        var response = send("GET", path, null, Map.of("Origin", "http://localhost:3000",
                "Accept", "application/json, application/problem+json"));
        assertThat(response.statusCode()).isEqualTo(200);
        assertJsonHeaders(response, "application/json");
        assertThat(response.headers().firstValue("Access-Control-Allow-Origin")).contains("http://localhost:3000");
        assertThat(response.headers().firstValue("Access-Control-Allow-Credentials")).isEmpty();
        var preflight = send("OPTIONS", path, null, Map.of("Origin", "http://localhost:3000",
                "Access-Control-Request-Method", "GET", "Access-Control-Request-Headers", "content-type,accept"));
        assertThat(preflight.statusCode()).isEqualTo(200);
        assertThat(preflight.headers().firstValue("Access-Control-Allow-Origin")).contains("http://localhost:3000");
        assertThat(preflight.headers().firstValue("Access-Control-Allow-Credentials")).isEmpty();
        var denied = send("OPTIONS", path, null, Map.of("Origin", "http://example.invalid",
                "Access-Control-Request-Method", "GET"));
        assertThat(denied.headers().firstValue("Access-Control-Allow-Origin")).isEmpty();
    }

    private void seedExpense(String date, String amount) {
        jdbc.update("INSERT INTO expenses (id, description, category, amount, expense_date) VALUES (?, ?, ?, ?, ?)",
                UUID.randomUUID(), "Despesa fictícia", "OUTROS", new BigDecimal(amount), LocalDate.parse(date));
    }

    private void assertSummary(String query, int year, int month, String total) throws Exception {
        var response = send("GET", SUMMARY_PATH + "?" + query, null, Map.of());
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        assertJsonHeaders(response, "application/json");
        var body = mapper.readTree(response.body());
        assertThat(body.propertyNames()).containsExactlyInAnyOrder("year", "month", "totalAmount", "currency");
        assertThat(body.get("year").isIntegralNumber()).isTrue();
        assertThat(body.get("year").intValue()).isEqualTo(year);
        assertThat(body.get("month").isIntegralNumber()).isTrue();
        assertThat(body.get("month").intValue()).isEqualTo(month);
        assertThat(body.get("totalAmount").isString()).isTrue();
        assertThat(body.get("totalAmount").stringValue()).isEqualTo(total);
        assertThat(body.get("currency").stringValue()).isEqualTo("BRL");
    }

    private void assertSummaryBadRequest(String path, String body) throws Exception {
        assertProblem(send("GET", path, body, Map.of("Content-Type", "application/json")),
                400, "INVALID_REQUEST", "invalid-request", SUMMARY_PATH);
    }

    private HttpResponse<String> post(Object body) throws Exception {
        return send("POST", PATH, mapper.writeValueAsString(body), Map.of("Content-Type", "application/json"));
    }

    private HttpResponse<String> send(String method, String path, String body, Map<String, String> headers) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(15))
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        headers.forEach(builder::header);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode assertProblem(HttpResponse<String> response, int status, String code, String type) {
        return assertProblem(response, status, code, type, PATH);
    }

    private JsonNode assertProblem(HttpResponse<String> response, int status, String code, String type, String instance) {
        assertThat(response.statusCode()).as(response.body()).isEqualTo(status);
        assertJsonHeaders(response, "application/problem+json");
        JsonNode body = mapper.readTree(response.body());
        assertThat(body.propertyNames()).containsExactlyInAnyOrder("type", "title", "status", "detail", "instance", "code", "errors");
        assertThat(body.get("status").intValue()).isEqualTo(status);
        assertThat(body.get("type").stringValue()).isEqualTo("urn:fintrack:problem:" + type);
        assertThat(body.get("code").stringValue()).isEqualTo(code);
        assertThat(body.get("instance").stringValue()).isEqualTo(instance);
        assertThat(body.get("title").stringValue()).isNotBlank();
        assertThat(body.get("detail").stringValue()).isNotBlank();
        assertThat(body.get("errors").isArray()).isTrue();
        assertThat(body.get("errors").size()).satisfies(size -> {
            if (status == 422) {
                assertThat(size).isPositive();
            } else {
                assertThat(size).isZero();
            }
        });
        return body;
    }

    private void assertJsonHeaders(HttpResponse<String> response, String contentType) {
        assertThat(response.headers().firstValue("Content-Type")).hasValueSatisfying(value -> assertThat(value).startsWith(contentType));
        assertThat(response.headers().firstValue("Cache-Control")).contains("no-store");
    }

    private void assertExpenseShape(JsonNode body) {
        assertThat(body.propertyNames()).containsExactlyInAnyOrder("id", "description", "category", "amount", "currency", "expenseDate");
        assertThat(body.get("id").stringValue()).isEqualTo(UUID.fromString(body.get("id").stringValue()).toString());
        assertThat(body.get("amount").isString()).isTrue();
        assertThat(body.get("amount").stringValue()).matches("(0|[1-9][0-9]{0,8})\\.[0-9]{2}");
        assertThat(body.get("currency").stringValue()).isEqualTo("BRL");
        assertThat(body.get("expenseDate").stringValue()).matches("[0-9]{4}-[0-9]{2}-[0-9]{2}");
    }

    private static Map<String, Object> validRequest() {
        return request("Despesa fictícia", "OUTROS", "35.90", "2026-12-19");
    }

    private static Map<String, Object> request(String description, String category, String amount, String date) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("description", description);
        body.put("category", category);
        body.put("amount", amount);
        body.put("expenseDate", date);
        return body;
    }
}
