package org.mahavirtrust.backend.repository;

import org.mahavirtrust.backend.entity.ExpenseAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExpenseAttachmentRepository extends JpaRepository<ExpenseAttachment, Long> {
    List<ExpenseAttachment> findByExpense_IdOrderByCreatedAtDesc(Long expenseId);
    Optional<ExpenseAttachment> findByIdAndExpense_Id(Long id, Long expenseId);
}
