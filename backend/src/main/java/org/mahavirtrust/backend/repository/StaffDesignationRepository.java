package org.mahavirtrust.backend.repository;

import org.mahavirtrust.backend.entity.StaffDesignation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StaffDesignationRepository extends JpaRepository<StaffDesignation, Long> {
    Optional<StaffDesignation> findByNameIgnoreCase(String name);
    List<StaffDesignation> findAllByOrderByNameAsc();
    List<StaffDesignation> findByActiveTrueOrderByNameAsc();
}
