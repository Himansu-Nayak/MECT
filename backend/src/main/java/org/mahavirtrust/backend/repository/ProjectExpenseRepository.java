package org.mahavirtrust.backend.repository;

import org.mahavirtrust.backend.entity.ProjectExpense;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectExpenseRepository extends JpaRepository<ProjectExpense, Long> {
    List<ProjectExpense> findByProject_IdOrderByCreatedAtDesc(Long projectId);
    List<ProjectExpense> findAllByOrderByCreatedAtDesc();
}
