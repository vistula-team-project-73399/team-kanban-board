package com.vistula.kanban.dto;

import com.vistula.kanban.model.Task;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** What the REST API shows about a task. */
public record TaskDto(Long id, Long projectId, String title, String description, String status, String priority,
                      LocalDate dueDate, String assignee, LocalDateTime createdAt) {

    public static TaskDto of(Task task) {
        return new TaskDto(task.getId(), task.getProject().getId(), task.getTitle(), task.getDescription(),
                task.getStatus(), task.getPriority(), task.getDueDate(),
                task.getAssignee() == null ? null : task.getAssignee().getUsername(), task.getCreatedAt());
    }
}
