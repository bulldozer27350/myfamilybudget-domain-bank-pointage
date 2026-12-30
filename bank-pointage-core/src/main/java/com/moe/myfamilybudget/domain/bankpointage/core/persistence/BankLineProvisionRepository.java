package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BankLineProvisionRepository extends JpaRepository<BankLineProvisionEntity, Long> {

    List<BankLineProvisionEntity> findAllByMonth(String month);

    Optional<BankLineProvisionEntity> findByMonthAndBudgetLineId(String month, String budgetLineId);

    void deleteAllByMonth(String month);

    List<BankLineProvisionEntity> findAllByWorkspaceId(UUID workspaceId);

    List<BankLineProvisionEntity> findAllByWorkspaceIdAndMonth(UUID workspaceId, String month);

    Optional<BankLineProvisionEntity> findByWorkspaceIdAndMonthAndBudgetLineId(UUID workspaceId, String month, String budgetLineId);
}
