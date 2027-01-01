package com.vistula.kanban;

import com.vistula.kanban.model.Task;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TaskModelTest {

    @Test
    void newTaskHasDefaultStatusAndPriority() {
        Task task = new Task();
        task.setTitle("Test task");
        assertEquals("TODO", task.getStatus());
        assertEquals("MEDIUM", task.getPriority());
    }

    @Test
    void taskStatusCanBeUpdated() {
        Task task = new Task();
        task.setStatus("DONE");
        assertEquals("DONE", task.getStatus());
    }
}
