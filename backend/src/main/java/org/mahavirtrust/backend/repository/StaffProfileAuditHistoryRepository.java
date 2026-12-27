package org.mahavirtrust.backend.repository;

import org.mahavirtrust.backend.entity.StaffProfileAuditHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StaffProfileAuditHistoryRepository extends JpaRepository<StaffProfileAuditHistory, Long> {
    List<StaffProfileAuditHistory> findByStaff_IdOrderByCreatedAtDesc(Long staffId);
}
