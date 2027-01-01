package com.vistula.kanban.controller;

import com.vistula.kanban.dto.ProjectDto;
import com.vistula.kanban.dto.TaskDto;
import com.vistula.kanban.dto.TaskRequest;
import com.vistula.kanban.model.Project;
import com.vistula.kanban.model.Task;
import com.vistula.kanban.repository.ProjectRepository;
import com.vistula.kanban.repository.TaskRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api")
public class ApiController {

    private static final Set<String> STATUSES = Set.of("TODO", "IN_PROGRESS", "DONE");

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;

    public ApiController(ProjectRepository projectRepository, TaskRepository taskRepository) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
    }

    @GetMapping("/projects")
    public List<ProjectDto> getAllProjects() {
        return projectRepository.findAll().stream().map(ProjectDto::of).toList();
    }

    @GetMapping("/projects/{projectId}/tasks")
    public List<TaskDto> getTasksByProject(@PathVariable Long projectId) {
        findProject(projectId);
        return taskRepository.findByProjectIdOrderByCreatedAtDesc(projectId).stream().map(TaskDto::of).toList();
    }

    @GetMapping("/projects/{projectId}/stats")
    public Map<String, Object> getProjectStats(@PathVariable Long projectId) {
        findProject(projectId);
        Map<String, Object> result = new HashMap<>();
        STATUSES.forEach(status -> result.put(status, 0L));
        for (Object[] row : taskRepository.countTasksByStatus(projectId)) {
            result.put(row[0].toString(), ((Number) row[1]).longValue());
        }
        result.put("overdue", taskRepository.countOverdueTasks(projectId));
        return result;
    }

    @PostMapping("/projects/{projectId}/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskDto createTask(@PathVariable Long projectId, @Valid @RequestBody TaskRequest request) {
        Task task = new Task();
        task.setProject(findProject(projectId));
        return save(task, request);
    }

    @PutMapping("/tasks/{taskId}")
    public TaskDto updateTask(@PathVariable Long taskId, @Valid @RequestBody TaskRequest request) {
        return save(findTask(taskId), request);
    }

    @PatchMapping("/tasks/{taskId}/status")
    public TaskDto updateTaskStatus(@PathVariable Long taskId, @RequestParam String status) {
        if (!STATUSES.contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be TODO, IN_PROGRESS or DONE");
        }
        Task task = findTask(taskId);
        task.setStatus(status);
        return TaskDto.of(taskRepository.save(task));
    }

    @DeleteMapping("/tasks/{taskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTask(@PathVariable Long taskId) {
        taskRepository.delete(findTask(taskId));
    }

    private TaskDto save(Task task, TaskRequest request) {
        task.setTitle(request.title().trim());
        task.setDescription(request.description());
        task.setPriority(request.priority());
        task.setDueDate(request.dueDate());
        return TaskDto.of(taskRepository.save(task));
    }

    private Project findProject(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
    }

    private Task findTask(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));
    }
}
