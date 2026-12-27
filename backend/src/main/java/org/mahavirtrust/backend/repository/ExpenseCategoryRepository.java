package org.mahavirtrust.backend.repository;

import org.mahavirtrust.backend.entity.ExpenseCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExpenseCategoryRepository extends JpaRepository<ExpenseCategory, Long> {
    Optional<ExpenseCategory> findByNameIgnoreCase(String name);
    List<ExpenseCategory> findByActiveTrueOrderByNameAsc();
    List<ExpenseCategory> findAllByOrderByNameAsc();
}
