package dev.fintrack.incomes;

import dev.fintrack.periods.DatePeriod;

import org.springframework.stereotype.Service;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import dev.fintrack.entries.EntryVersion;
import dev.fintrack.entries.EntryEditException;
import dev.fintrack.entries.VersionedRecord;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IncomeService {
    private final IncomeRepository repository;
    private final IncomeValidator validator;
    private final EntityManager entityManager;

    IncomeService(IncomeRepository repository, IncomeValidator validator, EntityManager entityManager) {
        this.repository = repository;
        this.validator = validator;
        this.entityManager = entityManager;
    }

    @Transactional
    public IncomeResponse create(CreateIncomeRequest request) {
        var data = validator.validate(request);
        Income income = repository.save(new Income(data.description(), data.category(), data.amount(), data.receivedDate()));
        return IncomeResponse.from(income);
    }

    @Transactional(readOnly = true)
    public VersionedRecord<IncomeResponse> get(UUID id) {
        var record = repository.findById(id).orElseThrow(() -> new EntryEditException(404));
        return new VersionedRecord<>(IncomeResponse.from(record),
                EntryVersion.tag("income", id, record.getVersion()));
    }

    @Transactional
    public IncomeResponse update(UUID id, CreateIncomeRequest request, String tag) {
        var data = validator.validate(request);
        EntryVersion.require(tag);
        var record = repository.findById(id).orElseThrow(() -> new EntryEditException(404));
        EntryVersion.check(tag, "income", id, record.getVersion());
        boolean changed = record.replace(data.description(), data.category(), data.amount(), data.receivedDate());
        if (!changed) entityManager.lock(record, LockModeType.OPTIMISTIC_FORCE_INCREMENT);
        entityManager.flush();
        // Transaction interceptor completes the commit before the controller confirms success.
        return IncomeResponse.from(record);
    }

    @Transactional(readOnly = true)
    public IncomeListResponse list() {
        return list(null, null);
    }

    @Transactional(readOnly = true)
    public IncomeListResponse list(String startDate, String endDate) {
        return list(DatePeriod.parse(startDate, endDate));
    }

    @Transactional(readOnly = true)
    public IncomeListResponse list(DatePeriod period) {
        var incomes = period == null ? repository.findAllByOrderByReceivedDateDescIdAsc()
                : repository.findAllByReceivedDateBetweenOrderByReceivedDateDescIdAsc(period.startDate(), period.endDate());
        return new IncomeListResponse(incomes.stream()
                .map(IncomeResponse::from).toList());
    }

}
