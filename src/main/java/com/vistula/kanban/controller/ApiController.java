package com.vistula.kanban.controller;

import com.vistula.kanban.model.Project;
import com.vistula.kanban.model.Task;
import com.vistula.kanban.repository.ProjectRepository;
import com.vistula.kanban.repository.TaskRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;

    public ApiController(ProjectRepository projectRepository, TaskRepository taskRepository) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
    }

    @GetMapping("/projects")
    public List<Project> getAllProjects() {
        return projectRepository.findAll();
    }

    @GetMapping("/projects/{projectId}/tasks")
    public List<Task> getTasksByProject(@PathVariable Long projectId) {
        return taskRepository.findByProjectIdOrderByCreatedAtDesc(projectId);
    }

    @GetMapping("/projects/{projectId}/stats")
    public Map<String, Object> getProjectStats(@PathVariable Long projectId) {
        Map<String, Object> result = new HashMap<>();
        for (Object[] row : taskRepository.countTasksByStatus(projectId)) {
            result.put(row[0].toString(), ((Number) row[1]).longValue());
        }
        result.put("overdue", taskRepository.countOverdueTasks(projectId));
        return result;
    }

    @PatchMapping("/tasks/{taskId}/status")
    public ResponseEntity<Task> updateTaskStatus(@PathVariable Long taskId, @RequestParam String status) {
        return taskRepository.findById(taskId)
                .map(task -> {
                    task.setStatus(status);
                    return ResponseEntity.ok(taskRepository.save(task));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/tasks/{taskId}")
    public ResponseEntity<Void> deleteTask(@PathVariable Long taskId) {
        if (!taskRepository.existsById(taskId)) {
            return ResponseEntity.notFound().build();
        }
        taskRepository.deleteById(taskId);
        return ResponseEntity.noContent().build();
    }
}
