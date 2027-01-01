package com.vistula.kanban.dto;

import com.vistula.kanban.model.Project;

import java.time.LocalDateTime;

/** What the REST API shows about a project. The owner is only a name: no email, no password hash. */
public record ProjectDto(Long id, String name, String description, String owner, LocalDateTime createdAt) {

    public static ProjectDto of(Project project) {
        return new ProjectDto(project.getId(), project.getName(), project.getDescription(),
                project.getOwner().getUsername(), project.getCreatedAt());
    }
}
