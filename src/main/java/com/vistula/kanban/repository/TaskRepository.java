package com.vistula.kanban.repository;

import com.vistula.kanban.model.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findByProjectIdOrderByCreatedAtDesc(Long projectId);

    // Практический SQL: статистика задач по статусам для конкретного проекта
    @Query(value = "SELECT status, COUNT(*) FROM tasks WHERE project_id = :projectId GROUP BY status", nativeQuery = true)
    List<Object[]> countTasksByStatus(@Param("projectId") Long projectId);

    // Практический SQL: просроченные незавершённые задачи
    @Query(value = "SELECT COUNT(*) FROM tasks WHERE project_id = :projectId AND status <> 'DONE' AND due_date < CURRENT_DATE", nativeQuery = true)
    Long countOverdueTasks(@Param("projectId") Long projectId);
}