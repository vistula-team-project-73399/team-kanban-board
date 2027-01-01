package com.vistula.kanban.repository;

import com.vistula.kanban.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    List<Project> findByOwnerUsername(String username);
}