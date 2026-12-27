package org.mahavirtrust.backend.repository;

import org.mahavirtrust.backend.entity.ExpenseStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExpenseStatusHistoryRepository extends JpaRepository<ExpenseStatusHistory, Long> {
    List<ExpenseStatusHistory> findByExpense_IdOrderByCreatedAtAsc(Long expenseId);
}
