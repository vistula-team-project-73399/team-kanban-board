package com.vistula.kanban.controller;

import com.vistula.kanban.model.Comment;
import com.vistula.kanban.model.Project;
import com.vistula.kanban.model.Task;
import com.vistula.kanban.model.User;
import com.vistula.kanban.repository.CommentRepository;
import com.vistula.kanban.repository.ProjectRepository;
import com.vistula.kanban.repository.TaskRepository;
import com.vistula.kanban.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/projects")
public class BoardController {

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final CommentRepository commentRepository;

    public BoardController(ProjectRepository projectRepository,
                           TaskRepository taskRepository,
                           UserRepository userRepository,
                           CommentRepository commentRepository) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.commentRepository = commentRepository;
    }

    @GetMapping
    public String listProjects(Authentication auth, Model model) {
        List<Project> projects = projectRepository.findAll();
        model.addAttribute("projects", projects);
        model.addAttribute("username", auth.getName());
        return "projects";
    }

    @PostMapping
    public String createProject(@RequestParam String name,
                                @RequestParam(required = false) String description,
                                Authentication auth) {
        User owner = userRepository.findByUsername(auth.getName()).orElseThrow();
        projectRepository.save(new Project(name, description, owner));
        return "redirect:/projects";
    }

    @GetMapping("/{projectId}")
    public String viewBoard(@PathVariable Long projectId, Model model, Authentication auth) {
        Project project = projectRepository.findById(projectId).orElseThrow();
        List<Task> tasks = taskRepository.findByProjectIdOrderByCreatedAtDesc(projectId);

        List<Task> todoTasks = tasks.stream().filter(t -> "TODO".equals(t.getStatus())).toList();
        List<Task> inProgressTasks = tasks.stream().filter(t -> "IN_PROGRESS".equals(t.getStatus())).toList();
        List<Task> doneTasks = tasks.stream().filter(t -> "DONE".equals(t.getStatus())).toList();

        // Статистика через наш native SQL-запрос
        Map<String, Long> stats = new HashMap<>();
        stats.put("TODO", 0L);
        stats.put("IN_PROGRESS", 0L);
        stats.put("DONE", 0L);
        for (Object[] row : taskRepository.countTasksByStatus(projectId)) {
            stats.put(row[0].toString(), ((Number) row[1]).longValue());
        }
        Long overdueCount = taskRepository.countOverdueTasks(projectId);

        model.addAttribute("project", project);
        model.addAttribute("todoTasks", todoTasks);
        model.addAttribute("inProgressTasks", inProgressTasks);
        model.addAttribute("doneTasks", doneTasks);
        model.addAttribute("stats", stats);
        model.addAttribute("overdueCount", overdueCount);
        model.addAttribute("users", userRepository.findAll());
        model.addAttribute("username", auth.getName());
        return "board";
    }

    @PostMapping("/{projectId}/tasks")
    public String createTask(@PathVariable Long projectId,
                             @RequestParam String title,
                             @RequestParam(required = false) String description,
                             @RequestParam(defaultValue = "MEDIUM") String priority,
                             @RequestParam(required = false) String dueDate,
                             @RequestParam(required = false) Long assigneeId) {
        Project project = projectRepository.findById(projectId).orElseThrow();
        Task task = new Task();
        task.setTitle(title);
        task.setDescription(description);
        task.setPriority(priority);
        task.setStatus("TODO");
        task.setProject(project);
        if (dueDate != null && !dueDate.isBlank()) {
            task.setDueDate(LocalDate.parse(dueDate));
        }
        if (assigneeId != null) {
            userRepository.findById(assigneeId).ifPresent(task::setAssignee);
        }
        taskRepository.save(task);
        return "redirect:/projects/" + projectId;
    }

    @PostMapping("/{projectId}/tasks/{taskId}/status")
    public String updateStatus(@PathVariable Long projectId,
                               @PathVariable Long taskId,
                               @RequestParam String status) {
        Task task = taskRepository.findById(taskId).orElseThrow();
        task.setStatus(status);
        taskRepository.save(task);
        return "redirect:/projects/" + projectId;
    }

    @PostMapping("/{projectId}/tasks/{taskId}/delete")
    public String deleteTask(@PathVariable Long projectId, @PathVariable Long taskId) {
        taskRepository.deleteById(taskId);
        return "redirect:/projects/" + projectId;
    }

    @GetMapping("/{projectId}/tasks/{taskId}")
    public String taskDetails(@PathVariable Long projectId, @PathVariable Long taskId, Model model) {
        Task task = taskRepository.findById(taskId).orElseThrow();
        List<Comment> comments = commentRepository.findByTaskIdOrderByCreatedAtAsc(taskId);
        model.addAttribute("projectId", projectId);
        model.addAttribute("task", task);
        model.addAttribute("comments", comments);
        return "task";
    }

    @PostMapping("/{projectId}/tasks/{taskId}/comments")
    public String addComment(@PathVariable Long projectId,
                             @PathVariable Long taskId,
                             @RequestParam String content,
                             Authentication auth) {
        Task task = taskRepository.findById(taskId).orElseThrow();
        User author = userRepository.findByUsername(auth.getName()).orElseThrow();
        commentRepository.save(new Comment(content, task, author));
        return "redirect:/projects/" + projectId + "/tasks/" + taskId;
    }
}