package dev.fintrack.expenses;

import dev.fintrack.periods.DatePeriod;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.http.HttpHeaders;
import dev.fintrack.entries.EntryVersion;

@RestController
@RequestMapping("/api/v1/expenses")
public class ExpenseController {
    private final ExpenseService service;

    ExpenseController(ExpenseService service) {
        this.service = service;
    }

    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ExpenseResponse> get(@PathVariable String id) {
        var result = service.get(EntryVersion.id(id));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).eTag(result.etag()).body(result.body());
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ExpenseResponse> update(@PathVariable String id,
            @RequestBody CreateExpenseRequest request, @RequestHeader HttpHeaders headers) {
        var result = service.update(EntryVersion.id(id), request,
                EntryVersion.header(headers.getOrEmpty(HttpHeaders.IF_MATCH)));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(result);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ExpenseResponse> create(@RequestBody CreateExpenseRequest request) {
        ExpenseResponse expense = service.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore()).body(expense);
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ExpenseListResponse> list(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.list(startDate, endDate));
    }

    @GetMapping(value = "/summary", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ExpenseSummaryResponse> summary(@RequestParam String year, @RequestParam String month) {
        var period = DatePeriod.parseMonth(year, month);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.summary(period));
    }
}
