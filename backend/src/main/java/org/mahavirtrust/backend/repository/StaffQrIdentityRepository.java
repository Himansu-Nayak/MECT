package org.mahavirtrust.backend.repository;

import org.mahavirtrust.backend.entity.StaffQrIdentity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StaffQrIdentityRepository extends JpaRepository<StaffQrIdentity, Long> {
    Optional<StaffQrIdentity> findByTokenHash(String tokenHash);
    Optional<StaffQrIdentity> findByStaff_IdAndActiveTrue(Long staffId);
    List<StaffQrIdentity> findByStaff_IdOrderByIssuedAtDesc(Long staffId);
}
