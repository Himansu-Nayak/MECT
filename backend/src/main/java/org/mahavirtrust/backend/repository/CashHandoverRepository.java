package org.mahavirtrust.backend.repository;

import org.mahavirtrust.backend.entity.CashHandover;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CashHandoverRepository extends JpaRepository<CashHandover, Long> {
    Optional<CashHandover> findByHandoverReference(String handoverReference);
    List<CashHandover> findByStaff_IdOrderByCreatedAtDesc(Long staffId);
    List<CashHandover> findAllByOrderByCreatedAtDesc();
}
