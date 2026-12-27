package dev.fintrack;

import java.math.BigDecimal;
import java.time.LocalDate;

import dev.fintrack.financial.FinancialSummaryController;
import dev.fintrack.financial.FinancialSummaryRepository;
import dev.fintrack.financial.FinancialSummaryService;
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
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(FinancialSummaryController.class)
@Import(FinancialSummaryService.class)
class FinancialWebTests {
    private static final String PATH = "/api/v1/financial-summary";
    @Autowired private MockMvc mvc;
    @MockitoBean private FinancialSummaryRepository repository;

    @Test
    void passesInclusiveExtremeMonthBoundsAndAllowsNegativeAndLargeResults() throws Exception {
        when(repository.totals(any(), any())).thenReturn(new FinancialSummaryRepository.Totals(
                new BigDecimal("0.10"), new BigDecimal("90071992547409.93")));
        mvc.perform(get(PATH).servletPath(PATH).queryParam("year", "9999").queryParam("month", "12"))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.balance").value("-90071992547409.83"));
        verify(repository).totals(LocalDate.of(9999, 12, 1), LocalDate.of(9999, 12, 31));
    }

    @Test
    void rejectsInvalidQueriesBeforeRepositoryAndPreservesNegotiation() throws Exception {
        mvc.perform(get(PATH).servletPath(PATH)).andExpect(status().isBadRequest());
        mvc.perform(get(PATH).servletPath(PATH).queryParam("year", "2026").queryParam("month", "01"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.instance").value(PATH));
        mvc.perform(get(PATH).servletPath(PATH).queryParam("year", "2026").queryParam("month", "1", "1"))
                .andExpect(status().isBadRequest());
        mvc.perform(get(PATH).servletPath(PATH).queryParam("year", "2026").queryParam("month", "1").accept("text/html"))
                .andExpect(status().isNotAcceptable()).andExpect(jsonPath("$.code").value("NOT_ACCEPTABLE"));
        verifyNoInteractions(repository);
    }

    @Test
    void returnsErrorsRatherThanPartialOrSyntheticZeroTotals() throws Exception {
        when(repository.totals(any(), any())).thenThrow(new DataAccessResourceFailureException("secret"));
        mvc.perform(get(PATH).servletPath(PATH).queryParam("year", "2026").queryParam("month", "1"))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.instance").value(PATH))
                .andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"))
                .andExpect(jsonPath("$.incomeTotal").doesNotExist())
                .andExpect(jsonPath("$.detail").value("O serviço está temporariamente indisponível."));
        doThrow(new IllegalStateException("secret")).when(repository).totals(any(), any());
        mvc.perform(get(PATH).servletPath(PATH).queryParam("year", "2026").queryParam("month", "1"))
                .andExpect(status().isInternalServerError()).andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.balance").doesNotExist());
    }

    @Test
    void permitsLocalPreflightWithoutCallingRepository() throws Exception {
        mvc.perform(options(PATH).servletPath(PATH).header("Origin", "http://localhost:3000")
                .header("Access-Control-Request-Method", "GET").header("Access-Control-Request-Headers", "content-type,accept"))
                .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
        verifyNoInteractions(repository);
    }
}
