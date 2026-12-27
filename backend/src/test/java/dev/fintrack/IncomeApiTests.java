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
class IncomeApiTests {
    private static final String PATH = "/api/v1/incomes";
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
        jdbc.update("DELETE FROM incomes");
    }

    @AfterEach
    void removeTestCommitFailureTrigger() {
        jdbc.execute("DROP TRIGGER IF EXISTS test_fail_expense_commit ON incomes");
        jdbc.execute("DROP FUNCTION IF EXISTS test_fail_expense_commit()");
    }

    @Test
    void createsAndListsACommittedIncomeWithTheExactResponseContract() throws Exception {
        var response = post(request("  Almoço\u00A0", "SALARIO", "85.50", "2026-12-18"));
        assertThat(response.statusCode()).isEqualTo(201);
        assertJsonHeaders(response, "application/json");
        assertThat(response.headers().firstValue("Location")).isEmpty();
        JsonNode created = mapper.readTree(response.body());
        assertIncomeShape(created);
        assertThat(created.get("description").stringValue()).isEqualTo("Almoço");
        assertThat(created.get("category").stringValue()).isEqualTo("SALARIO");
        assertThat(created.get("amount").stringValue()).isEqualTo("85.50");
        assertThat(created.get("receivedDate").stringValue()).isEqualTo("2026-12-18");
        UUID id = UUID.fromString(created.get("id").stringValue());
        assertThat(jdbc.queryForObject("SELECT amount FROM incomes WHERE id = ?", BigDecimal.class, id))
                .isEqualTo(new BigDecimal("85.50"));
        assertThat(jdbc.queryForObject("SELECT received_date FROM incomes WHERE id = ?", LocalDate.class, id))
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
            assertIncomeShape(body);
            assertThat(body.get("amount").stringValue()).isEqualTo(entry.getValue());
            assertThat(jdbc.queryForObject("SELECT amount FROM incomes WHERE id = ?", BigDecimal.class,
                    UUID.fromString(body.get("id").stringValue()))).isEqualTo(new BigDecimal(entry.getValue()));
        }
        JsonNode items = mapper.readTree(send("GET", PATH, null, Map.of()).body()).get("items");
        assertThat(items.valueStream().map(item -> item.get("amount").stringValue()).toList())
                .containsExactlyInAnyOrderElementsOf(cases.values());
    }

    @Test
    void acceptsAllCategoriesUnicodeDescriptionLimitAndAncientCivilDate() throws Exception {
        for (String category : List.of("SALARIO", "FREELANCE", "RENDIMENTOS", "REEMBOLSO", "VENDAS", "PRESENTE", "OUTROS")) {
            var response = post(request("\u2000" + "😀".repeat(120) + "\u0085", category, "1", "0001-01-01"));
            assertThat(response.statusCode()).isEqualTo(201);
            JsonNode body = mapper.readTree(response.body());
            assertThat(body.get("description").stringValue()).isEqualTo("😀".repeat(120));
            assertThat(body.get("category").stringValue()).isEqualTo(category);
            assertThat(body.get("receivedDate").stringValue()).isEqualTo("0001-01-01");
            assertThat(jdbc.queryForObject("SELECT received_date FROM incomes WHERE id = ?", LocalDate.class,
                    UUID.fromString(body.get("id").stringValue()))).isEqualTo(LocalDate.of(1, 1, 1));
        }
    }

    @Test
    void permitsDeliberateDuplicateIncomesWithDistinctIds() throws Exception {
        var request = request("Despesa repetida", "OUTROS", "35.90", "2026-12-19");
        var first = post(request);
        var second = post(request);
        assertThat(first.statusCode()).isEqualTo(201);
        assertThat(second.statusCode()).isEqualTo(201);
        assertThat(mapper.readTree(first.body()).get("id")).isNotEqualTo(mapper.readTree(second.body()).get("id"));
        assertThat(countIncomes()).isEqualTo(2);
    }

    @ParameterizedTest
    @MethodSource("invalidStructures")
    void rejectsInvalidJsonStructureWithoutCoercionOrPersistence(Object body) throws Exception {
        assertProblem(post(body), 400, "INVALID_REQUEST", "invalid-request");
        assertThat(countIncomes()).isZero();
    }

    static Stream<Object> invalidStructures() {
        List<Object> cases = new ArrayList<>();
        cases.add(null);
        cases.add(List.of());
        cases.add("text");
        cases.add(35);
        for (String field : List.of("description", "category", "amount", "receivedDate")) {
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
        assertThat(countIncomes()).isZero();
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
        assertThat(countIncomes()).isZero();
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
                Arguments.of("receivedDate", "2026-02-29", "INVALID_DATE"),
                Arguments.of("receivedDate", "0000-01-01", "INVALID_DATE"),
                Arguments.of("receivedDate", "2026-12-19T00:00:00Z", "INVALID_DATE"),
                Arguments.of("receivedDate", "2026-12-20", "FUTURE_DATE"));
    }

    @Test
    void checksStructureBeforeDomainAndReturnsAllIndependentDomainErrors() throws Exception {
        var request = request(" ", "INVALID", "1.230", "2026-12-20");
        request.put("extra", "value");
        assertProblem(post(request), 400, "INVALID_REQUEST", "invalid-request");
        request.remove("extra");
        JsonNode problem = assertProblem(post(request), 422, "VALIDATION_ERROR", "validation-error");
        assertThat(problem.get("errors").valueStream().map(error -> error.get("field").stringValue()).toList())
                .containsExactlyInAnyOrder("description", "category", "amount", "receivedDate");
        assertThat(countIncomes()).isZero();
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
        assertThat(countIncomes()).isZero();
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
        assertThat(countIncomes()).isZero();
    }

    @Test
    void ordersEveryRecordByReceivedDateThenUnsignedUuidWithoutPagination() throws Exception {
        record Seed(UUID id, LocalDate date) { }
        List<Seed> seeds = new ArrayList<>();
        for (int index = 0; index < 31; index++) {
            String prefix = index % 2 == 0 ? "80000000" : "10000000";
            UUID id = UUID.fromString(prefix + "-0000-4000-8000-" + String.format("%012d", index));
            LocalDate date = LocalDate.of(2026, 12, 19).minusDays(index % 3);
            seeds.add(new Seed(id, date));
            jdbc.update("INSERT INTO incomes (id, description, category, amount, received_date) VALUES (?, ?, ?, ?, ?)",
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
                CREATE CONSTRAINT TRIGGER test_fail_expense_commit AFTER INSERT ON incomes
                DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION test_fail_expense_commit()
                """);
        var response = post(validRequest());
        assertProblem(response, 500, "INTERNAL_ERROR", "internal-error");
        assertThat(response.body()).doesNotContain("deferred", "SQL", "EXCEPTION", "test_fail_expense_commit");
        assertThat(countIncomes()).isZero();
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

    private long countIncomes() {
        return jdbc.queryForObject("SELECT count(*) FROM incomes", Long.class);
    }

    // AC-FP-01/02/03/06/08/14: real PostgreSQL selection, unsigned UUID order and unchanged DTOs.
    @Test
    void filtersInclusiveBoundariesSameDayAndEmptyPeriodsWithoutChangingTheCollection() throws Exception {
        for (String date : List.of("2026-10-31", "2026-11-01", "2026-11-15", "2026-11-30", "2026-12-01",
                "2024-02-29", "0001-01-01")) {
            assertThat(post(request("Fictícia " + date, "OUTROS", "1.00", date)).statusCode()).isEqualTo(201);
        }
        long count = countIncomes();
        var response = send("GET", PATH + "?endDate=2026-11-30&startDate=2026-11-01", null, Map.of());
        assertThat(response.statusCode()).isEqualTo(200);
        assertJsonHeaders(response, "application/json");
        var body = mapper.readTree(response.body());
        assertThat(body.propertyNames()).containsExactly("items");
        var items = body.get("items");
        assertThat(items.valueStream().map(item -> item.get("receivedDate").stringValue()).toList())
                .containsExactly("2026-11-30", "2026-11-15", "2026-11-01");
        items.valueStream().forEach(this::assertIncomeShape);
        for (String date : List.of("0001-01-01", "2024-02-29", "2026-11-15", "2099-01-01", "9999-12-31")) {
            var day = send("GET", PATH + "?startDate=" + date + "&endDate=" + date, null, Map.of());
            assertThat(day.statusCode()).isEqualTo(200);
            assertJsonHeaders(day, "application/json");
            assertThat(mapper.readTree(day.body()).get("items").size()).isEqualTo(date.compareTo("2026-12-21") > 0 ? 0 : 1);
        }
        assertThat(mapper.readTree(send("GET", PATH + "?startDate=0001-01-01&endDate=9999-12-31", null, Map.of())
                .body()).get("items").size()).isEqualTo((int) count);
        assertThat(mapper.readTree(send("GET", PATH, null, Map.of()).body()).get("items").size()).isEqualTo((int) count);
        assertThat(countIncomes()).isEqualTo(count);
    }

    @Test
    void filtersMoreThan31MatchingRowsAndOrdersSameDayUuidsByUnsignedBytes() throws Exception {
        List<String> ids = new ArrayList<>();
        for (int index = 0; index < 40; index++) {
            String id = (index % 2 == 0 ? "80000000" : "10000000") + "-0000-4000-8000-" + String.format("%012d", index);
            ids.add(id);
            jdbc.update("INSERT INTO incomes (id, description, category, amount, received_date) VALUES (?, ?, ?, ?, ?)",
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
        assertThat(countIncomes()).isZero();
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

    private void assertIncomeShape(JsonNode body) {
        assertThat(body.propertyNames()).containsExactlyInAnyOrder("id", "description", "category", "amount", "currency", "receivedDate");
        assertThat(body.get("id").stringValue()).isEqualTo(UUID.fromString(body.get("id").stringValue()).toString());
        assertThat(body.get("amount").isString()).isTrue();
        assertThat(body.get("amount").stringValue()).matches("(0|[1-9][0-9]{0,8})\\.[0-9]{2}");
        assertThat(body.get("currency").stringValue()).isEqualTo("BRL");
        assertThat(body.get("receivedDate").stringValue()).matches("[0-9]{4}-[0-9]{2}-[0-9]{2}");
    }

    private static Map<String, Object> validRequest() {
        return request("Despesa fictícia", "OUTROS", "35.90", "2026-12-19");
    }

    private static Map<String, Object> request(String description, String category, String amount, String date) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("description", description);
        body.put("category", category);
        body.put("amount", amount);
        body.put("receivedDate", date);
        return body;
    }
}
