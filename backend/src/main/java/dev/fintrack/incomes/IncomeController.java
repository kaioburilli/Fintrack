package dev.fintrack.incomes;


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

@RestController
@RequestMapping("/api/v1/incomes")
public class IncomeController {
    private final IncomeService service;

    IncomeController(IncomeService service) {
        this.service = service;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<IncomeResponse> create(@RequestBody CreateIncomeRequest request) {
        IncomeResponse income = service.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore()).body(income);
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<IncomeListResponse> list(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        var period = IncomePeriod.parse(startDate, endDate);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.list(period));
    }
}
