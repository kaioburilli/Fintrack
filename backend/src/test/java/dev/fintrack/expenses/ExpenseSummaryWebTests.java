package dev.fintrack.expenses;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExpenseController.class)
@Import({ExpenseService.class, ExpenseValidator.class})
class ExpenseSummaryWebTests {
    private static final String PATH = "/api/v1/expenses/summary";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ExpenseRepository repository;

    @MockitoBean
    private jakarta.persistence.EntityManager entityManager;

    @Test
    void callsOnlyTheScalarRepositoryQueryWithInclusiveMonthBounds() throws Exception {
        var first = LocalDate.of(9999, 12, 1);
        var last = LocalDate.of(9999, 12, 31);
        when(repository.sumAmountByExpenseDateBetween(first, last)).thenReturn(new BigDecimal("1999999999.98"));
        mvc.perform(get(PATH).servletPath(PATH).queryParam("year", "9999").queryParam("month", "12"))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.year").value(9999)).andExpect(jsonPath("$.month").value(12))
                .andExpect(jsonPath("$.totalAmount").value("1999999999.98"))
                .andExpect(jsonPath("$.currency").value("BRL"));
        verify(repository).sumAmountByExpenseDateBetween(first, last);
        verifyNoMoreInteractions(repository);
    }

    @Test
    void rejectsMissingInvalidAndRepeatedQueryBeforePersistence() throws Exception {
        mvc.perform(get(PATH).servletPath(PATH)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.instance").value(PATH));
        mvc.perform(get(PATH).servletPath(PATH).queryParam("year", "2026").queryParam("month", "01"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        mvc.perform(get(PATH).servletPath(PATH).queryParam("year", "2026").queryParam("month", "1", "2"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors").isEmpty());
        verifyNoInteractions(repository);
    }

    @Test
    void returnsZeroOnlyAfterACompletedEmptyAggregateAndReportsStorageFailure() throws Exception {
        mvc.perform(get(PATH).servletPath(PATH).queryParam("year", "2026").queryParam("month", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalAmount").value("0.00"));
        when(repository.sumAmountByExpenseDateBetween(any(), any()))
                .thenThrow(new DataAccessResourceFailureException("private database details"));
        mvc.perform(get(PATH).servletPath(PATH).queryParam("year", "2026").queryParam("month", "1"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.instance").value(PATH))
                .andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"))
                .andExpect(jsonPath("$.totalAmount").doesNotExist());
    }

    @Test
    void preservesProblemDetailsForUnexpectedFailuresAndMediaNegotiation() throws Exception {
        mvc.perform(get(PATH).servletPath(PATH).queryParam("year", "2026").queryParam("month", "1")
                .accept("text/html"))
                .andExpect(status().isNotAcceptable()).andExpect(jsonPath("$.instance").value(PATH))
                .andExpect(jsonPath("$.code").value("NOT_ACCEPTABLE"));
        verifyNoInteractions(repository);
        when(repository.sumAmountByExpenseDateBetween(any(), any())).thenThrow(new IllegalStateException("internal"));
        mvc.perform(get(PATH).servletPath(PATH).queryParam("year", "2026").queryParam("month", "1"))
                .andExpect(status().isInternalServerError()).andExpect(jsonPath("$.instance").value(PATH))
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"));
    }

    @Test
    void acceptsSummaryPreflightAndPreservesTheExistingCollectionRoutes() throws Exception {
        String collection = "/api/v1/expenses";
        mvc.perform(options(PATH).servletPath(PATH).queryParam("year", "2026").queryParam("month", "1")
                .header("Origin", "http://localhost:3000").header("Access-Control-Request-Method", "GET")
                .header("Access-Control-Request-Headers", "content-type,accept"))
                .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
        mvc.perform(get(collection).servletPath(collection)).andExpect(status().isOk())
                .andExpect(content().json("{\"items\":[]}"));
        mvc.perform(get(collection).servletPath(collection).queryParam("startDate", "2026-11-01")
                .queryParam("endDate", "2026-11-30")).andExpect(status().isOk())
                .andExpect(content().json("{\"items\":[]}"));
        mvc.perform(get(collection).servletPath(collection).queryParam("year", "2026").queryParam("month", "1"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.instance").value(collection));
        mvc.perform(post(collection).servletPath(collection).queryParam("year", "2026").queryParam("month", "1")
                .contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.instance").value(collection));
        verify(repository).findAllByOrderByExpenseDateDescIdAsc();
        verify(repository).findAllByExpenseDateBetweenOrderByExpenseDateDescIdAsc(LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30));
        verifyNoMoreInteractions(repository);
    }
}
