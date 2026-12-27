package org.mahavirtrust.backend.repository;

import org.mahavirtrust.backend.entity.CollectionProject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CollectionProjectRepository extends JpaRepository<CollectionProject, Long> {
    @Query(value = "SELECT * FROM collection_projects WHERE id = :id FOR UPDATE", nativeQuery = true)
    Optional<CollectionProject> findByIdForUpdate(@Param("id") Long id);

    Optional<CollectionProject> findByProjectCode(String projectCode);
    List<CollectionProject> findAllByOrderByCreatedAtDesc();
    List<CollectionProject> findByStatusAndPublicVisibleTrueOrderByCreatedAtAsc(String status);
    long countByStatus(String status);
}
