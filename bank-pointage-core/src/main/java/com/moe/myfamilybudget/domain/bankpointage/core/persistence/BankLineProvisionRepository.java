package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BankLineProvisionRepository extends JpaRepository<BankLineProvisionEntity, Long> {

    List<BankLineProvisionEntity> findAllByMonth(String month);

    Optional<BankLineProvisionEntity> findByMonthAndBudgetLineId(String month, String budgetLineId);

    void deleteAllByMonth(String month);
}
