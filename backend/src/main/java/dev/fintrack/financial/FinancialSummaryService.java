package dev.fintrack.financial;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FinancialSummaryService {
    private final FinancialSummaryRepository repository;

    FinancialSummaryService(FinancialSummaryRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public FinancialSummaryResponse summary(YearMonth period) {
        var totals = repository.totals(period.atDay(1), period.atEndOfMonth());
        return new FinancialSummaryResponse(period.getYear(), period.getMonthValue(),
                decimal(totals.income()), decimal(totals.expense()),
                decimal(totals.income().subtract(totals.expense())), "BRL");
    }

    private String decimal(BigDecimal value) {
        return value.setScale(2, RoundingMode.UNNECESSARY).toPlainString();
    }
}
