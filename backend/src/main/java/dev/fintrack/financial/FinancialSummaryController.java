package dev.fintrack.financial;

import dev.fintrack.periods.DatePeriod;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FinancialSummaryController {
    private final FinancialSummaryService service;

    FinancialSummaryController(FinancialSummaryService service) {
        this.service = service;
    }

    @GetMapping(value = "/api/v1/financial-summary", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<FinancialSummaryResponse> summary(@RequestParam String year, @RequestParam String month) {
        var period = DatePeriod.parseMonth(year, month);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.summary(period));
    }
}
