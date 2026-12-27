package dev.fintrack.incomes;


import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IncomeService {
    private final IncomeRepository repository;
    private final IncomeValidator validator;

    IncomeService(IncomeRepository repository, IncomeValidator validator) {
        this.repository = repository;
        this.validator = validator;
    }

    @Transactional
    public IncomeResponse create(CreateIncomeRequest request) {
        var data = validator.validate(request);
        Income income = repository.save(new Income(data.description(), data.category(), data.amount(), data.receivedDate()));
        return IncomeResponse.from(income);
    }

    @Transactional(readOnly = true)
    public IncomeListResponse list() {
        return list(null, null);
    }

    @Transactional(readOnly = true)
    public IncomeListResponse list(String startDate, String endDate) {
        return list(IncomePeriod.parse(startDate, endDate));
    }

    @Transactional(readOnly = true)
    public IncomeListResponse list(IncomePeriod period) {
        var incomes = period == null ? repository.findAllByOrderByReceivedDateDescIdAsc()
                : repository.findAllByReceivedDateBetweenOrderByReceivedDateDescIdAsc(period.startDate(), period.endDate());
        return new IncomeListResponse(incomes.stream()
                .map(IncomeResponse::from).toList());
    }

}
