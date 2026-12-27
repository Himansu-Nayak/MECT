package org.mahavirtrust.backend.repository;

import org.mahavirtrust.backend.entity.FinancialLedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FinancialLedgerEntryRepository extends JpaRepository<FinancialLedgerEntry, Long> {
    List<FinancialLedgerEntry> findAllByOrderByCreatedAtDesc();
    List<FinancialLedgerEntry> findByProject_IdOrderByCreatedAtDesc(Long projectId);
    List<FinancialLedgerEntry> findByStaff_IdOrderByCreatedAtDesc(Long staffId);
    boolean existsByEventTypeAndDonation_Id(String eventType, Long donationId);
    boolean existsByEventTypeAndDonation_IdAndNotesContaining(String eventType, Long donationId, String notesFragment);
    boolean existsByEventTypeAndCashCollection_Id(String eventType, Long cashCollectionId);
}
