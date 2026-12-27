package dev.fintrack.incomes;


import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface IncomeRepository extends JpaRepository<Income, UUID> {
    List<Income> findAllByOrderByReceivedDateDescIdAsc();
    List<Income> findAllByReceivedDateBetweenOrderByReceivedDateDescIdAsc(LocalDate startDate, LocalDate endDate);

}
