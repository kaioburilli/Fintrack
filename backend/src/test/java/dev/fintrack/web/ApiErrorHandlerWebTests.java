package dev.fintrack.web;

import java.util.List;

import dev.fintrack.entries.EntryEditException;
import dev.fintrack.expenses.ExpenseController;
import dev.fintrack.expenses.ExpenseService;
import dev.fintrack.financial.FinancialSummaryController;
import dev.fintrack.financial.FinancialSummaryService;
import dev.fintrack.incomes.IncomeController;
import dev.fintrack.incomes.IncomeService;
import dev.fintrack.periods.DatePeriod;
import dev.fintrack.validation.FieldError;
import dev.fintrack.validation.RequestValidationException;
import jakarta.persistence.OptimisticLockException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Do not import the advice explicitly: discovery must cover every real controller.
@WebMvcTest({ExpenseController.class, IncomeController.class, FinancialSummaryController.class})
class ApiErrorHandlerWebTests {
    private static final String ID = "00000000-0000-4000-8000-000000000001";

    @Autowired private MockMvc mvc;
    @MockitoBean private ExpenseService expenses;
    @MockitoBean private IncomeService incomes;
    @MockitoBean private FinancialSummaryService financial;

    @ParameterizedTest
    @CsvSource({"/api/v1/incomes,startDate,2026-12-01,endDate,2026-11-30",
            "/api/v1/expenses/summary,year,0000,month,12",
            "/api/v1/financial-summary,year,2026,month,01"})
    void preservesInvalidPeriodErrors(String path, String firstName, String firstValue,
            String secondName, String secondValue) throws Exception {
        assertProblem(mvc.perform(get(path).servletPath(path).queryParam(firstName, firstValue)
                .queryParam(secondName, secondValue)), path, 400, "invalid-request", "INVALID_REQUEST",
                "Requisição inválida", "A estrutura da requisição não corresponde ao contrato da operação.", true);
        verifyNoInteractions(expenses, incomes, financial);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/expenses", "/api/v1/incomes"})
    void preservesStructuralAndFieldErrorsForBothDomains(String path) throws Exception {
        assertProblem(mvc.perform(post(path).servletPath(path).contentType("application/json").content("{}")),
                path, 400, "invalid-request", "INVALID_REQUEST", "Requisição inválida",
                "A estrutura da requisição não corresponde ao contrato da operação.", true);
        verifyNoInteractions(expenses, incomes, financial);

        boolean income = path.endsWith("incomes");
        String field = income ? "receivedDate" : "expenseDate";
        String message = income
                ? "A data de recebimento não pode ser posterior ao dia atual em America/Sao_Paulo."
                : "A data da despesa não pode ser posterior ao dia atual em America/Sao_Paulo.";
        var failure = new RequestValidationException(List.of(new FieldError(field, "FUTURE_DATE", message)));
        when(expenses.create(any())).thenThrow(failure);
        when(incomes.create(any())).thenThrow(failure);
        String body = "{\"description\":\"Fictício\",\"category\":\"OUTROS\",\"amount\":\"1\",\""
                + field + "\":\"2099-01-01\"}";
        var response = mvc.perform(post(path).servletPath(path).contentType("application/json").content(body));
        assertProblem(response, path, 422, "validation-error", "VALIDATION_ERROR", "Dados inválidos",
                "Corrija os campos indicados e tente novamente.", false);
        response.andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].length()").value(3))
                .andExpect(jsonPath("$.errors[0].field").value(field))
                .andExpect(jsonPath("$.errors[0].code").value("FUTURE_DATE"))
                .andExpect(jsonPath("$.errors[0].message").value(message));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/expenses", "/api/v1/incomes",
            "/api/v1/expenses/summary", "/api/v1/financial-summary",
            "/api/v1/expenses/" + ID, "/api/v1/incomes/" + ID})
    void preservesSafeStorageAndUnexpectedErrorsAcrossAllReadRoutes(String path) throws Exception {
        failReads(new DataAccessResourceFailureException("private SQL password=secret"));
        assertProblem(mvc.perform(read(path)), path, 503, "service-unavailable", "SERVICE_UNAVAILABLE",
                "Serviço indisponível", "O serviço está temporariamente indisponível.", true);
        failReads(new IllegalStateException("private SQL password=secret"));
        assertProblem(mvc.perform(read(path)), path, 500, "internal-error", "INTERNAL_ERROR",
                "Falha interna", "Não foi possível concluir a operação.", true);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/expenses/" + ID, "/api/v1/incomes/" + ID})
    void preservesEditFailuresAndWrappedOptimisticConflictsForBothDomains(String path) throws Exception {
        failReads(new EntryEditException(404));
        assertProblem(mvc.perform(read(path)), path, 404, "record-not-found", "RECORD_NOT_FOUND",
                "Lançamento não encontrado", "O lançamento solicitado não foi encontrado.", true);
        failReads(new EntryEditException(428));
        assertProblem(mvc.perform(read(path)), path, 428, "version-required", "VERSION_REQUIRED",
                "Versão obrigatória", "Consulte o lançamento e envie o ETag recebido no cabeçalho If-Match.", true);
        for (var failure : List.of(new EntryEditException(412),
                new RuntimeException(new OptimisticLockException("secret")),
                new RuntimeException(new OptimisticLockingFailureException("secret")))) {
            failReads(failure);
            assertProblem(mvc.perform(read(path)), path, 412, "version-conflict", "VERSION_CONFLICT",
                    "Lançamento alterado",
                    "O lançamento foi alterado por outro cliente. Carregue a versão atual antes de salvar novamente.", true);
        }
    }

    private MockHttpServletRequestBuilder read(String path) {
        var request = get(path).servletPath(path);
        if (path.endsWith("summary")) request.queryParam("year", "2026").queryParam("month", "12");
        return request;
    }

    private void failReads(RuntimeException failure) {
        doThrow(failure).when(expenses).list(any(), any());
        doThrow(failure).when(expenses).summary(any());
        doThrow(failure).when(expenses).get(any());
        doThrow(failure).when(incomes).list((DatePeriod) any());
        doThrow(failure).when(incomes).get(any());
        doThrow(failure).when(financial).summary(any());
    }

    private void assertProblem(ResultActions response, String path, int httpStatus, String type, String code,
            String title, String detail, boolean emptyErrors) throws Exception {
        response.andExpect(status().is(httpStatus))
                .andExpect(content().contentType("application/problem+json"))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$.type").value("urn:fintrack:problem:" + type))
                .andExpect(jsonPath("$.title").value(title))
                .andExpect(jsonPath("$.status").value(httpStatus))
                .andExpect(jsonPath("$.detail").value(detail))
                .andExpect(jsonPath("$.instance").value(path))
                .andExpect(jsonPath("$.code").value(code));
        if (emptyErrors) response.andExpect(jsonPath("$.errors").isEmpty());
    }
}
