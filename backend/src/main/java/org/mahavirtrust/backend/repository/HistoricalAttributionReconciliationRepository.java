package org.mahavirtrust.backend.repository;

import org.mahavirtrust.backend.entity.HistoricalAttributionReconciliation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistoricalAttributionReconciliationRepository
        extends JpaRepository<HistoricalAttributionReconciliation, Long> {
    boolean existsByDonation_IdAndEvidenceSourceAndEvidenceReference(
            Long donationId, String evidenceSource, String evidenceReference);
    List<HistoricalAttributionReconciliation> findByDonationReferenceOrderByReconciledAtDesc(String donationReference);
    List<HistoricalAttributionReconciliation> findAllByOrderByReconciledAtDesc();
}
