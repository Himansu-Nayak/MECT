package org.mahavirtrust.backend.repository;

import org.mahavirtrust.backend.entity.StaffProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StaffProfileRepository extends JpaRepository<StaffProfile, Long> {
    Optional<StaffProfile> findByAdminUser_Username(String username);
    Optional<StaffProfile> findByStaffCode(String staffCode);
    List<StaffProfile> findAllByOrderByCreatedAtDesc();
    long countByStatus(String status);
}
