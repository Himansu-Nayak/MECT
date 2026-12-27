package org.mahavirtrust.backend.repository;

import org.mahavirtrust.backend.entity.CashCollection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CashCollectionRepository extends JpaRepository<CashCollection, Long> {
    Optional<CashCollection> findByCollectionReference(String collectionReference);
    List<CashCollection> findByStaff_IdOrderByCreatedAtDesc(Long staffId);
    List<CashCollection> findByProject_IdOrderByCreatedAtDesc(Long projectId);
    List<CashCollection> findAllByOrderByCreatedAtDesc();
}
