package org.mahavirtrust.backend.repository;

import org.mahavirtrust.backend.entity.BankDeposit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BankDepositRepository extends JpaRepository<BankDeposit, Long> {
    List<BankDeposit> findAllByOrderByCreatedAtDesc();
}
