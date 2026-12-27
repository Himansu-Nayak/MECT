package org.mahavirtrust.backend.repository;

import org.mahavirtrust.backend.entity.ProjectExpense;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectExpenseRepository extends JpaRepository<ProjectExpense, Long> {
    List<ProjectExpense> findByProject_IdOrderByCreatedAtDesc(Long projectId);
    List<ProjectExpense> findByStaff_IdOrderByCreatedAtDesc(Long staffId);
    List<ProjectExpense> findAllByOrderByCreatedAtDesc();
    Optional<ProjectExpense> findByExpenseReference(String expenseReference);
}
