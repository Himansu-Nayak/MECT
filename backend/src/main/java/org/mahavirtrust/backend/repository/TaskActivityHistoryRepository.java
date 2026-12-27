package org.mahavirtrust.backend.repository;

import org.mahavirtrust.backend.entity.TaskActivityHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskActivityHistoryRepository extends JpaRepository<TaskActivityHistory, Long> {
    List<TaskActivityHistory> findByTask_IdOrderByCreatedAtAsc(Long taskId);
}
