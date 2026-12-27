package org.mahavirtrust.backend.repository;

import org.mahavirtrust.backend.entity.ProjectTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectTaskRepository extends JpaRepository<ProjectTask, Long> {
    Optional<ProjectTask> findByTaskReference(String taskReference);
    List<ProjectTask> findAllByOrderByCreatedAtDesc();
    List<ProjectTask> findByAssignedStaff_IdOrderByCreatedAtDesc(Long staffId);
    List<ProjectTask> findByProject_IdOrderByCreatedAtDesc(Long projectId);
}
