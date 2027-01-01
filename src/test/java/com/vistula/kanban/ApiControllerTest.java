package com.vistula.kanban;

import com.vistula.kanban.model.Comment;
import com.vistula.kanban.model.Project;
import com.vistula.kanban.model.Task;
import com.vistula.kanban.model.User;
import com.vistula.kanban.repository.CommentRepository;
import com.vistula.kanban.repository.ProjectRepository;
import com.vistula.kanban.repository.TaskRepository;
import com.vistula.kanban.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Sends real HTTP requests through security, controller and database. */
@SpringBootTest
@AutoConfigureMockMvc
class ApiControllerTest {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired ProjectRepository projects;
    @Autowired TaskRepository tasks;
    @Autowired CommentRepository comments;
    @Autowired PasswordEncoder encoder;

    Project project;
    Task task;

    @BeforeEach
    void prepareData() {
        comments.deleteAll();
        tasks.deleteAll();
        projects.deleteAll();
        users.deleteAll();
        User anna = users.save(new User("anna", "anna@test.pl", encoder.encode("secret123")));
        project = projects.save(new Project("Test project", null, anna));
        task = new Task();
        task.setTitle("First task");
        task.setDueDate(LocalDate.now().minusDays(1));
        task.setProject(project);
        task.setAssignee(anna);
        task = tasks.save(task);
        comments.save(new Comment("Hello", task, anna));
    }

    @Test
    void apiRequiresLogin() throws Exception {
        mvc.perform(get("/api/projects")).andExpect(status().isUnauthorized());
        mvc.perform(get("/projects").accept(MediaType.TEXT_HTML)).andExpect(status().is3xxRedirection());
    }

    @Test
    void apiNeverShowsPasswordHashOrEmail() throws Exception {
        for (String url : new String[]{"/api/projects", "/api/projects/" + project.getId() + "/tasks"}) {
            mvc.perform(get(url).with(httpBasic("anna", "secret123")))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("anna")))
                    .andExpect(content().string(not(containsString("passwordHash"))))
                    .andExpect(content().string(not(containsString("$2a$"))))
                    .andExpect(content().string(not(containsString("anna@test.pl"))));
        }
    }

    @Test
    void createAndUpdateTask() throws Exception {
        mvc.perform(post("/api/projects/" + project.getId() + "/tasks").with(httpBasic("anna", "secret123"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"New\",\"priority\":\"HIGH\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("TODO"));
        mvc.perform(put("/api/tasks/" + task.getId()).with(httpBasic("anna", "secret123"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Renamed\",\"priority\":\"LOW\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Renamed"));
    }

    @Test
    void wrongValuesAreRejected() throws Exception {
        mvc.perform(post("/api/projects/" + project.getId() + "/tasks").with(httpBasic("anna", "secret123"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"\",\"priority\":\"HUGE\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/tasks/" + task.getId() + "/status").param("status", "HELLO")
                .with(httpBasic("anna", "secret123"))).andExpect(status().isBadRequest());
        mvc.perform(get("/api/projects/999999/tasks").with(httpBasic("anna", "secret123")))
                .andExpect(status().isNotFound());
    }

    @Test
    void statusChangeIsVisibleInStatistics() throws Exception {
        String stats = "/api/projects/" + project.getId() + "/stats";
        mvc.perform(get(stats).with(httpBasic("anna", "secret123")))
                .andExpect(jsonPath("$.TODO").value(1)).andExpect(jsonPath("$.overdue").value(1));
        mvc.perform(patch("/api/tasks/" + task.getId() + "/status").param("status", "DONE")
                .with(httpBasic("anna", "secret123"))).andExpect(status().isOk());
        mvc.perform(get(stats).with(httpBasic("anna", "secret123")))
                .andExpect(jsonPath("$.DONE").value(1)).andExpect(jsonPath("$.overdue").value(0));
    }

    @Test
    void deleteRemovesTaskWithComments() throws Exception {
        mvc.perform(delete("/api/tasks/" + task.getId()).with(httpBasic("anna", "secret123")))
                .andExpect(status().isNoContent());
        assertFalse(tasks.existsById(task.getId()));
    }
}
