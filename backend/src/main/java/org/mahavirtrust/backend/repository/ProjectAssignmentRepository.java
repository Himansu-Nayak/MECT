package org.mahavirtrust.backend.repository;

import org.mahavirtrust.backend.entity.ProjectAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectAssignmentRepository extends JpaRepository<ProjectAssignment, Long> {
    List<ProjectAssignment> findByStaff_Id(Long staffId);
    List<ProjectAssignment> findByStaff_IdAndActiveTrue(Long staffId);
    List<ProjectAssignment> findByProject_IdAndActiveTrue(Long projectId);
    Optional<ProjectAssignment> findByProject_IdAndStaff_Id(Long projectId, Long staffId);
}
